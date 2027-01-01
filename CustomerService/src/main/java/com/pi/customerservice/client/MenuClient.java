package com.pi.customerservice.client;

import com.pi.customerservice.dto.MenuResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "menu-service", url = "${services.menu-url}")
public interface MenuClient {
    @GetMapping("/restaurants/{restaurantId}/menus")
    List<MenuResponse> findByRestaurant(@PathVariable("restaurantId") Long restaurantId);
}
