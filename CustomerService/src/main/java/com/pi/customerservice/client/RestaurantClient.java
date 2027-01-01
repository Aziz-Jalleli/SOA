package com.pi.customerservice.client;

import com.pi.customerservice.dto.RestaurantResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "restaurant-service", url = "${services.restaurant-url}")
public interface RestaurantClient {
    @GetMapping("/restaurants")
    List<RestaurantResponse> findAll(@RequestParam(name = "ville", required = false) String ville);
}
