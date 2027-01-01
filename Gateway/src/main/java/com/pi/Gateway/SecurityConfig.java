package com.pi.Gateway;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

@Configuration
public class SecurityConfig {
    private static final Pattern CUSTOMER_PATH = Pattern.compile("^/customers/(\\d+)(?:/.*)?$");
    private static final Pattern CUSTOMER_ORDERS_PATH = Pattern.compile("^/orders/customer/(\\d+)$");
    private static final Pattern RESTAURANT_MENU_PATH = Pattern.compile("^/restaurants/(\\d+)/menus(?:/.*)?$");
    private static final Pattern RESTAURANT_TICKET_PATH = Pattern.compile("^/tickets/restaurant/(\\d+)(?:/.*)?$");
    private static final Pattern RESTAURANT_ORDER_PATH = Pattern.compile("^/orders/restaurant/(\\d+)/\\d+(?:/saga)?$");
    private static final Pattern COURIER_LIST_PATH = Pattern.compile("^/deliveries/courier/([^/]+)$");
    private static final Pattern COURIER_STATUS_PATH = Pattern.compile("^/deliveries/courier/([^/]+)/\\d+/status$");

    @Bean
    SecurityFilterChain gatewaySecurity(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/restaurants/**").authenticated()
                        .requestMatchers("/customers/**").hasAnyRole("customer", "admin")
                        .requestMatchers(HttpMethod.GET, "/orders").hasRole("admin")
                        .requestMatchers(HttpMethod.GET, "/orders/customer/**").hasAnyRole("customer", "admin")
                        .requestMatchers(HttpMethod.GET, "/payments").hasRole("admin")
                        .requestMatchers("/restaurants/*/menus", "/restaurants/*/menus/**").hasAnyRole("restaurant", "admin")
                        .requestMatchers(HttpMethod.GET, "/orders/**", "/payments/**", "/deliveries/**", "/tickets/**", "/courtiers/**").hasAnyRole("admin", "courier", "restaurant")
                        .requestMatchers("/deliveries/**", "/tickets/**").hasAnyRole("admin", "courier", "restaurant")
                        .anyRequest().hasRole("admin"))
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                    Map<String, Object> access = token.getClaimAsMap("realm_access");
                    Object roles = access == null ? null : access.get("roles");
                    List<SimpleGrantedAuthority> authorities = roles instanceof Collection<?> values
                            ? values.stream().filter(String.class::isInstance).map(String.class::cast)
                                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList()
                            : List.of();
                    return new JwtAuthenticationToken(token, authorities);
                })))
                .addFilterAfter(new CustomerOwnershipFilter(), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    private static class CustomerOwnershipFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof JwtAuthenticationToken jwt) {
                String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
                boolean admin = hasRole(jwt, "admin");
                if (!admin && hasRole(jwt, "restaurant")) {
                    Matcher restaurantOrderMatch = RESTAURANT_ORDER_PATH.matcher(path);
                    if (path.startsWith("/orders/") && (!restaurantOrderMatch.matches()
                            || !claimMatches(jwt, "restaurant_id", restaurantOrderMatch.group(1)))) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                    Matcher menuMatch = RESTAURANT_MENU_PATH.matcher(path);
                    if (menuMatch.matches() && !claimMatches(jwt, "restaurant_id", menuMatch.group(1))) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                    if (path.startsWith("/tickets")) {
                        Matcher ticketMatch = RESTAURANT_TICKET_PATH.matcher(path);
                        if (!ticketMatch.matches() || !claimMatches(jwt, "restaurant_id", ticketMatch.group(1))) {
                            response.sendError(HttpServletResponse.SC_FORBIDDEN);
                            return;
                        }
                    }
                }
                if (!admin && hasRole(jwt, "courier") && path.startsWith("/deliveries")) {
                    Matcher listMatch = COURIER_LIST_PATH.matcher(path);
                    Matcher statusMatch = COURIER_STATUS_PATH.matcher(path);
                    boolean listAccess = request.getMethod().equals("GET") && listMatch.matches()
                            && claimMatches(jwt, "courier_cin", listMatch.group(1));
                    boolean statusAccess = request.getMethod().equals("PUT") && statusMatch.matches()
                            && claimMatches(jwt, "courier_cin", statusMatch.group(1));
                    if (!listAccess && !statusAccess) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                }
                if (admin) {
                    chain.doFilter(request, response);
                    return;
                }
                Matcher match = CUSTOMER_PATH.matcher(path);
                if (path.equals("/customers") || path.startsWith("/customers/")) {
                    if (!match.matches()) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                    Object customerId = jwt.getToken().getClaim("customer_id");
                    if (customerId == null || !match.group(1).equals(customerId.toString())) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                }
                if (path.startsWith("/orders/customer/")) {
                    Matcher orderMatch = CUSTOMER_ORDERS_PATH.matcher(path);
                    Object customerId = jwt.getToken().getClaim("customer_id");
                    if (!orderMatch.matches() || customerId == null || !orderMatch.group(1).equals(customerId.toString())) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                }
            }
            chain.doFilter(request, response);
        }

        private static boolean hasRole(JwtAuthenticationToken jwt, String role) {
            return jwt.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
        }

        private static boolean claimMatches(JwtAuthenticationToken jwt, String claim, String expected) {
            Object value = jwt.getToken().getClaim(claim);
            return value != null && expected.equals(value.toString());
        }
    }
}
