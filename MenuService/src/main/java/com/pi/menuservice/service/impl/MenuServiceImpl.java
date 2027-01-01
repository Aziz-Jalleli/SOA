package com.pi.menuservice.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pi.menuservice.dto.MenuRequest;
import com.pi.menuservice.dto.MenuResponse;
import com.pi.menuservice.entity.Menu;
import com.pi.menuservice.exception.ResourceNotFoundException;
import com.pi.menuservice.mapper.MenuMapper;
import com.pi.menuservice.repository.MenuRepository;
import com.pi.menuservice.service.MenuService;

@Service
@Transactional(readOnly = true)
public class MenuServiceImpl implements MenuService {

	private final MenuRepository menuRepository;
	private final MenuMapper menuMapper;

	public MenuServiceImpl(MenuRepository menuRepository, MenuMapper menuMapper) {
		this.menuRepository = menuRepository;
		this.menuMapper = menuMapper;
	}

	@Override
	@Transactional
	public MenuResponse create(Long restaurantId, MenuRequest request) {
		Menu saved = menuRepository.save(menuMapper.toEntity(request, restaurantId));
		return menuMapper.toResponse(saved);
	}

	@Override
	public List<MenuResponse> findByRestaurant(Long restaurantId) {
		return menuRepository.findByRestaurantId(restaurantId).stream().map(menuMapper::toResponse).toList();
	}

	@Override
	public MenuResponse findById(Long restaurantId, Long menuId) {
		return menuMapper.toResponse(getMenuOrThrow(restaurantId, menuId));
	}

	@Override
	@Transactional
	public MenuResponse update(Long restaurantId, Long menuId, MenuRequest request) {
		Menu menu = getMenuOrThrow(restaurantId, menuId);
		menuMapper.updateEntity(menu, request);
		return menuMapper.toResponse(menuRepository.save(menu));
	}

	@Override
	@Transactional
	public void delete(Long restaurantId, Long menuId) {
		menuRepository.delete(getMenuOrThrow(restaurantId, menuId));
	}

	private Menu getMenuOrThrow(Long restaurantId, Long menuId) {
		return menuRepository.findByIdAndRestaurantId(menuId, restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Menu " + menuId + " introuvable pour le restaurant " + restaurantId));
	}
}
