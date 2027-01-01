package com.pi.restaurantservice.service.impl;

import java.util.List;

import com.pi.restaurantservice.OrderService.model.OrderCreatedEventMessage;
import com.pi.restaurantservice.OrderService.model.OrderResponseEventMessage;
import com.pi.restaurantservice.OrderService.model.MenuValidationRequest;
import com.pi.restaurantservice.OrderService.model.MenuValidationResult;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pi.restaurantservice.dto.RestaurantRequest;
import com.pi.restaurantservice.dto.RestaurantResponse;
import com.pi.restaurantservice.entity.Restaurant;
import com.pi.restaurantservice.exception.ResourceNotFoundException;
import com.pi.restaurantservice.mapper.RestaurantMapper;
import com.pi.restaurantservice.repository.RestaurantRepository;
import com.pi.restaurantservice.service.RestaurantService;

@Service
@Transactional(readOnly = true)
public class RestaurantServiceImpl implements RestaurantService {

	private final RestaurantRepository restaurantRepository;
	private final RestaurantMapper restaurantMapper;
	private final KafkaTemplate<String, Object> kafkaTemplate;

	public RestaurantServiceImpl(RestaurantRepository restaurantRepository,
	                             RestaurantMapper restaurantMapper,
	                             KafkaTemplate<String, Object> kafkaTemplate) {
		this.restaurantRepository = restaurantRepository;
		this.restaurantMapper = restaurantMapper;
		this.kafkaTemplate = kafkaTemplate;
	}

	@Override
	@Transactional
	public RestaurantResponse create(RestaurantRequest request) {
		Restaurant saved = restaurantRepository.save(restaurantMapper.toEntity(request));
		return restaurantMapper.toResponse(saved);
	}

	@Override
	public List<RestaurantResponse> findAll(String ville) {
		List<Restaurant> restaurants = (ville == null || ville.isBlank())
				? restaurantRepository.findAll()
				: restaurantRepository.findByAdresseVilleIgnoreCase(ville.trim());
		return restaurants.stream().map(restaurantMapper::toResponse).toList();
	}

	@Override
	public RestaurantResponse findById(Long id) {
		return restaurantMapper.toResponse(getOrThrow(id));
	}

	@Override
	@Transactional
	public RestaurantResponse update(Long id, RestaurantRequest request) {
		Restaurant restaurant = getOrThrow(id);
		restaurantMapper.updateEntity(restaurant, request);
		return restaurantMapper.toResponse(restaurantRepository.save(restaurant));
	}

	@Override
	@Transactional
	public void delete(Long id) {
		restaurantRepository.delete(getOrThrow(id));
	}

	private Restaurant getOrThrow(Long id) {
		return restaurantRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant introuvable avec l'id " + id));
	}
	@KafkaListener(topics = "order-topic", groupId = "restaurant-service")
	public void consume(OrderCreatedEventMessage event) {
		if (!restaurantRepository.existsById(event.getRestaurantId())) {
			kafkaTemplate.send("order-response-topic", String.valueOf(event.getOrderId()),
					new OrderResponseEventMessage(event.getOrderId(), event.getRestaurantId(), false, "Restaurant introuvable"));
			return;
		}
		kafkaTemplate.send("menu-validation-requests", String.valueOf(event.getOrderId()),
				new MenuValidationRequest(event.getOrderId(), event.getRestaurantId(), event.getMenuIds()));
	}

	@KafkaListener(topics = "menu-validation-results", groupId = "restaurant-service",
			properties = "spring.json.value.default.type=com.pi.restaurantservice.OrderService.model.MenuValidationResult")
	public void onMenuValidationResult(MenuValidationResult result) {
		kafkaTemplate.send("order-response-topic", String.valueOf(result.getOrderId()),
				new OrderResponseEventMessage(result.getOrderId(), result.getRestaurantId(), result.isAvailable(), result.getWhy()));
	}
}
