package com.pi.customerservice.dto;

import java.util.List;

public record OrderResponse(Long id, String status, Long consumerId, Long restaurantId,
                            List<OrderRequest.OrderLineItem> lineItems,
                            OrderRequest.DeliveryInfo deliveryInfo) { }
