package com.pi.customerservice.dto;

import java.util.List;

public record RestaurantCatalogItem(RestaurantResponse restaurant, List<MenuResponse> menus) { }
