package com.pi.restaurantservice.service.impl;

import java.util.List;

import com.pi.restaurantservice.OrderService.model.OrderCreatedEventMessage;
import com.pi.restaurantservice.OrderService.model.OrderResponseEventMessage;
import com.pi.restaurantservice.repository.MenuRepository;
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
	private final MenuRepository menuRepository;
	private final RestaurantMapper restaurantMapper;
	private final KafkaTemplate<String, OrderResponseEventMessage> kafkaTemplate;

	public RestaurantServiceImpl(RestaurantRepository restaurantRepository,
	                             MenuRepository menuRepository,
	                             RestaurantMapper restaurantMapper,
	                             KafkaTemplate<String, OrderResponseEventMessage> kafkaTemplate) {
		this.restaurantRepository = restaurantRepository;
		this.menuRepository = menuRepository;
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
		System.out.println("Order reçu : " + event);

		boolean available = true;
		String why = "OK";

		if (!restaurantRepository.existsById(event.getRestaurantId())) {
			available = false;
			why = "Restaurant introuvable";
		} else {
			for (Long menuId : event.getMenuIds()) {
				boolean menuOk = menuRepository
						.findByIdAndRestaurantId(menuId, event.getRestaurantId())
						.isPresent();
				if (!menuOk) {
					available = false;
					why = "Menu " + menuId + " indisponible pour le restaurant " + event.getRestaurantId();
					break;
				}
			}
		}

		OrderResponseEventMessage response = new OrderResponseEventMessage(
				event.getOrderId(), event.getRestaurantId(), available, why);

		kafkaTemplate.send("order-response-topic", String.valueOf(event.getOrderId()), response);
	}
}
