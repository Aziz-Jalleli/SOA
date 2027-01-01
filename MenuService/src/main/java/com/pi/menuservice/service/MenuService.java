package com.pi.menuservice.service;

import java.util.List;

import com.pi.menuservice.dto.MenuRequest;
import com.pi.menuservice.dto.MenuResponse;

public interface MenuService {

	MenuResponse create(Long restaurantId, MenuRequest request);

	List<MenuResponse> findByRestaurant(Long restaurantId);

	MenuResponse findById(Long restaurantId, Long menuId);

	MenuResponse update(Long restaurantId, Long menuId, MenuRequest request);

	void delete(Long restaurantId, Long menuId);
}
