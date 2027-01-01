package com.pi.OrderService.service;

import com.pi.OrderService.client.DeliveryClient;
import com.pi.OrderService.dto.OrderRequest;
import com.pi.OrderService.dto.OrderResponse;
import com.pi.OrderService.event.DeliveryCanceledEvent;
import com.pi.OrderService.event.OrderCancelledEvent;
import com.pi.OrderService.event.OrderCreatedEventMessage;
import com.pi.OrderService.integration.DeliverySetupRequest;
import com.pi.OrderService.integration.KitchenTicketRequest;
import com.pi.OrderService.integration.KitchenTicketAcceptedEvent;
import com.pi.OrderService.integration.KitchenTicketCancelRequest;
import com.pi.OrderService.integration.KitchenTicketCancelResult;
import com.pi.OrderService.exception.InvalidOrderStateException;
import com.pi.OrderService.exception.OrderNotFoundException;
import com.pi.OrderService.mapper.OrderMapper;
import com.pi.OrderService.model.Order;
import com.pi.OrderService.model.OrderLineItems;
import com.pi.OrderService.model.OrderStatus;
import com.pi.OrderService.model.OrderSaga;
import com.pi.OrderService.model.OrderSagaState;
import com.pi.OrderService.repository.OrderRepository;
import com.pi.OrderService.repository.OrderSagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private static final String ORDER_CREATED_TOPIC = "order-topic";
    private static final String ORDER_CANCELED_TOPIC = "order-canceled";

    private final OrderRepository repo;
    private final OrderSagaRepository sagaRepo;
    private final OrderMapper mapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final DeliveryClient deliveryClient;

    public OrderResponse createOrder(OrderRequest req) {
        Order order = mapper.toEntity(req);
        order.setStatus(OrderStatus.CREATED);
        Order savedOrder = repo.save(order);

        OrderSaga saga = new OrderSaga();
        saga.setOrderId(savedOrder.getId());
        saga.setState(OrderSagaState.WAITING_FOR_RESTAURANT);
        sagaRepo.save(saga);

        sendOrderCreatedMessage(savedOrder);

        return mapper.toResponse(savedOrder);
    }

    public OrderResponse cancelOrder(Long id) {
        Order order = find(id);
        if (order.getStatus() == OrderStatus.READY || order.getStatus() == OrderStatus.CANCELED) {
            throw new InvalidOrderStateException(
                    "Order " + id + " cannot be canceled in state " + order.getStatus());
        }

        deliveryClient.findByOrderId(id).ifPresent(d -> {
            if ("PICKED_UP".equals(d.getStatus()) || "DELIVERED".equals(d.getStatus())) {
                throw new InvalidOrderStateException(
                        "Order " + id + " cannot be canceled, delivery is " + d.getStatus());
            }
        });

        order.setStatus(OrderStatus.CANCELED);
        Order saved = repo.save(order);

        sendOrderCanceledMessage(saved);

        return mapper.toResponse(saved);
    }

    public void handleDeliveryCanceled(DeliveryCanceledEvent event) {
        Order order = repo.findById(event.orderId()).orElse(null);
        if (order == null) {
            log.warn("DeliveryCanceledEvent for unknown order {} (delivery {}), ignoring",
                    event.orderId(), event.deliveryId());
            return;
        }

        if (order.getDeliveryInfo() != null) {
            order.getDeliveryInfo().setDeliveryTime(0);
        }
        repo.save(order);

        log.info("Cancellation confirmed: delivery {} for order {} is CANCELED, deliveryTime cleared (order status: {})",
                event.deliveryId(), event.orderId(), order.getStatus());
    }

    public void handleRestaurantResponse(com.pi.OrderService.event.OrderResponseEventMessage event) {
        Order order = repo.findById(event.getOrderId()).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.CREATED) return;
        OrderSaga saga = findSaga(event.getOrderId());
        if (saga.getState() != OrderSagaState.WAITING_FOR_RESTAURANT) return;
        if (!event.isAvailable()) {
            order.setStatus(OrderStatus.REJECTED);
            repo.save(order);
            failSaga(saga, event.getWhy());
            return;
        }
        order.setStatus(OrderStatus.KITCHEN_PENDING);
        repo.save(order);
        saga.setState(OrderSagaState.WAITING_FOR_KITCHEN_TICKET);
        sagaRepo.save(saga);
        KitchenTicketRequest request = new KitchenTicketRequest(order.getId(), order.getRestaurantId(),
                order.getLineItems().stream()
                        .map(item -> new KitchenTicketRequest.KitchenLineItem(item.getIdMenu(), item.getQuantite()))
                        .toList());
        kafkaTemplate.send("kitchen-ticket-requests", String.valueOf(order.getId()), request);
    }

    public void handleKitchenResult(com.pi.OrderService.integration.KitchenTicketResult event) {
        Order order = repo.findById(event.getOrderId()).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.KITCHEN_PENDING) return;
        OrderSaga saga = findSaga(event.getOrderId());
        if (saga.getState() != OrderSagaState.WAITING_FOR_KITCHEN_TICKET) return;
        if (!event.isCreated()) {
            order.setStatus(OrderStatus.REJECTED);
            repo.save(order);
            failSaga(saga, event.getReason());
            return;
        }
        saga.setTicketId(event.getTicketId());
        saga.setState(OrderSagaState.WAITING_FOR_KITCHEN_ACCEPTANCE);
        sagaRepo.save(saga);
    }

    public void handleKitchenAccepted(KitchenTicketAcceptedEvent event) {
        Order order = repo.findById(event.getOrderId()).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.KITCHEN_PENDING) return;
        OrderSaga saga = findSaga(event.getOrderId());
        if (saga.getState() != OrderSagaState.WAITING_FOR_KITCHEN_ACCEPTANCE) return;
        order.setStatus(OrderStatus.DELIVERY_PENDING);
        repo.save(order);
        saga.setState(OrderSagaState.WAITING_FOR_DELIVERY);
        saga.setTicketId(event.getTicketId());
        sagaRepo.save(saga);
        DeliverySetupRequest request = new DeliverySetupRequest(order.getId(), event.getTicketId(),
                order.getRestaurantId(), order.getConsumerId(), order.getDeliveryInfo().getDeliveryAdress());
        kafkaTemplate.send("delivery-setup-requests", String.valueOf(order.getId()), request);
    }

    public void handleDeliverySetupResult(com.pi.OrderService.integration.DeliverySetupResult event) {
        Order order = repo.findById(event.getOrderId()).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.DELIVERY_PENDING) return;
        OrderSaga saga = findSaga(event.getOrderId());
        if (saga.getState() != OrderSagaState.WAITING_FOR_DELIVERY) return;
        if (event.isCreated()) {
            order.setStatus(OrderStatus.CONFIRMED);
            repo.save(order);
            saga.setDeliveryId(event.getDeliveryId());
            saga.setState(OrderSagaState.COMPLETED);
            saga.setFailureReason(null);
            sagaRepo.save(saga);
        } else {
            order.setStatus(OrderStatus.REJECTED);
            repo.save(order);
            saga.setState(OrderSagaState.COMPENSATING_KITCHEN);
            saga.setFailureReason(event.getReason());
            sagaRepo.save(saga);
            kafkaTemplate.send("kitchen-ticket-cancel-requests", String.valueOf(order.getId()),
                    new KitchenTicketCancelRequest(order.getId(), saga.getTicketId(),
                            "Delivery setup failed: " + event.getReason()));
        }
    }

    public void handleKitchenCancellationResult(KitchenTicketCancelResult event) {
        OrderSaga saga = sagaRepo.findByOrderId(event.getOrderId()).orElse(null);
        if (saga == null || saga.getState() != OrderSagaState.COMPENSATING_KITCHEN) return;
        saga.setState(event.isCanceled() ? OrderSagaState.FAILED : OrderSagaState.COMPENSATION_FAILED);
        if (!event.isCanceled() && event.getReason() != null) {
            saga.setFailureReason(saga.getFailureReason() + " | Kitchen compensation failed: " + event.getReason());
        }
        sagaRepo.save(saga);
    }

    @Transactional(readOnly = true)
    public OrderSaga getSaga(Long orderId) {
        return sagaRepo.findByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private OrderSaga findSaga(Long orderId) {
        return sagaRepo.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalStateException("Saga not found for order " + orderId));
    }

    private void failSaga(OrderSaga saga, String reason) {
        saga.setState(OrderSagaState.FAILED);
        saga.setFailureReason(reason);
        sagaRepo.save(saga);
    }

    public OrderResponse reviseOrder(Long id, OrderRequest req) {
        Order order = find(id);
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new InvalidOrderStateException("Only CREATED orders can be revised");
        }
        order.setRestaurantId(req.restaurantId());
        order.setDeliveryInfo(mapper.toEntity(req.deliveryInfo()));
        order.getLineItems().clear();
        order.getLineItems().addAll(mapper.toEntityItems(req.lineItems(), order));
        return mapper.toResponse(repo.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return mapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForRestaurant(Long restaurantId, Long orderId) {
        Order order = find(orderId);
        if (!restaurantId.equals(order.getRestaurantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order belongs to another restaurant");
        }
        return mapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderSaga getSagaForRestaurant(Long restaurantId, Long orderId) {
        getOrderForRestaurant(restaurantId, orderId);
        return getSaga(orderId);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return repo.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForCustomer(Long customerId) {
        return repo.findAllByConsumerIdOrderByIdDesc(customerId).stream().map(mapper::toResponse).toList();
    }

    private void sendOrderCreatedMessage(Order savedOrder) {
        OrderCreatedEventMessage event = new OrderCreatedEventMessage(
                savedOrder.getId(),
                savedOrder.getRestaurantId(),
                savedOrder.getLineItems().stream().map(OrderLineItems::getIdMenu).toList());

        kafkaTemplate.send(ORDER_CREATED_TOPIC, String.valueOf(savedOrder.getId()), event);
    }

    private void sendOrderCanceledMessage(Order savedOrder) {
        OrderCancelledEvent event = new OrderCancelledEvent(
                savedOrder.getId(),
                "Order " + savedOrder.getId() + " was canceled");

        kafkaTemplate.send(ORDER_CANCELED_TOPIC, String.valueOf(savedOrder.getId()), event);
    }

    private Order find(Long id) {
        return repo.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
