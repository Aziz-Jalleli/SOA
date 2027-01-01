package com.pi.customerservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import java.util.List;

public record PlaceOrderRequest(
        @NotNull Long restaurantId,
        @NotEmpty List<@Valid LineItem> lineItems,
        @NotNull @Valid DeliveryInfo deliveryInfo) {
    public record LineItem(@NotNull Long idMenu, @Min(1) int quantite) { }
    public record DeliveryInfo(@Min(1) int deliveryTime, @jakarta.validation.constraints.NotBlank String deliveryAdress) { }
}
