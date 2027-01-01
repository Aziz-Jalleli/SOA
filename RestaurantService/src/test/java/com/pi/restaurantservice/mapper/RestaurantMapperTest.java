package com.pi.restaurantservice.mapper;

import static org.assertj.core.api.Assertions.assertThat;


import org.junit.jupiter.api.Test;

import com.pi.restaurantservice.dto.AdresseRequest;
import com.pi.restaurantservice.dto.RestaurantRequest;
import com.pi.restaurantservice.dto.RestaurantResponse;
import com.pi.restaurantservice.entity.Restaurant;

class RestaurantMapperTest {

	private final RestaurantMapper restaurantMapper = new RestaurantMapper();

	@Test
	void restaurant_isMappedWithItsAddress() {
		RestaurantRequest request = new RestaurantRequest(" Chez Salah ",
				new AdresseRequest("12B", "Rue de la Liberté", "Cité Ennasr", "Tunis"));

		Restaurant restaurant = restaurantMapper.toEntity(request);
		RestaurantResponse response = restaurantMapper.toResponse(restaurant);

		assertThat(response.nom()).isEqualTo("Chez Salah");
		assertThat(response.adresse().numero()).isEqualTo("12B");
		assertThat(response.adresse().rue()).isEqualTo("Rue de la Liberté");
		assertThat(response.adresse().cite()).isEqualTo("Cité Ennasr");
		assertThat(response.adresse().ville()).isEqualTo("Tunis");
	}

}
