package com.pi.deliveryservice.service;

import com.pi.deliveryservice.dto.DeliveryRequest;
import com.pi.deliveryservice.dto.DeliveryResponse;
import com.pi.deliveryservice.entity.DeliveryStatus;
import com.pi.deliveryservice.integration.CourierAssignmentResult;

import java.util.List;

public interface DeliveryService {

    DeliveryResponse createDelivery(DeliveryRequest request);

    DeliveryResponse getById(Long id);

    DeliveryResponse getByOrderId(Long orderId);

    List<DeliveryResponse> getAll(DeliveryStatus status);

    List<DeliveryResponse> getByCourier(String courierCin);

    DeliveryResponse assignCourier(Long id, String courierCin);

    void handleCourierAssignmentResult(CourierAssignmentResult result);

    DeliveryResponse updateStatus(Long id, DeliveryStatus status);
    DeliveryResponse updateStatusForCourier(Long id, String courierCin, DeliveryStatus status);
    void cancelByOrderId(Long orderId);
}
