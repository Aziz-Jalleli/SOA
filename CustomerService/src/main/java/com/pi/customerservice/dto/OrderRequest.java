package com.pi.customerservice.dto;

import java.util.List;

public record OrderRequest(Long consumerId, Long restaurantId, List<OrderLineItem> lineItems,
                           DeliveryInfo deliveryInfo) {
    public record OrderLineItem(Long id, int quantite, Long idMenu) { }
    public record DeliveryInfo(int deliveryTime, String deliveryAdress) { }
}
