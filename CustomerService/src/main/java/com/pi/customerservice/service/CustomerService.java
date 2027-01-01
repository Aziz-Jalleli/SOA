package com.pi.customerservice.service;

import com.pi.customerservice.client.*;
import com.pi.customerservice.dto.*;
import com.pi.customerservice.entity.Customer;
import com.pi.customerservice.repository.CustomerRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerService {
    private final CustomerRepository customers;
    private final RestaurantClient restaurants;
    private final MenuClient menus;
    private final OrderClient orders;
    private final PaymentClient payments;
    private final DeliveryClient deliveries;

    public CustomerService(CustomerRepository customers, RestaurantClient restaurants, MenuClient menus,
                           OrderClient orders, PaymentClient payments, DeliveryClient deliveries) {
        this.customers = customers;
        this.restaurants = restaurants;
        this.menus = menus;
        this.orders = orders;
        this.payments = payments;
        this.deliveries = deliveries;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        Customer customer = new Customer();
        customer.setNom(request.nom().trim());
        customer.setEmail(request.email().trim().toLowerCase());
        customer.setTelephone(request.telephone().trim());
        customer.setAdresse(request.adresse().trim());
        return response(customers.save(customer));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll() { return customers.findAll().stream().map(this::response).toList(); }

    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) { return response(customer(id)); }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = customer(id);
        customer.setNom(request.nom().trim());
        customer.setEmail(request.email().trim().toLowerCase());
        customer.setTelephone(request.telephone().trim());
        customer.setAdresse(request.adresse().trim());
        return response(customers.save(customer));
    }

    @Transactional
    public void delete(Long id) { customers.delete(customer(id)); }

    @Transactional(readOnly = true)
    public List<RestaurantCatalogItem> catalog(String ville) {
        return restaurants.findAll(ville).stream()
                .map(restaurant -> new RestaurantCatalogItem(restaurant, menus.findByRestaurant(restaurant.id())))
                .toList();
    }

    public OrderResponse placeOrder(Long customerId, PlaceOrderRequest request) {
        customer(customerId);
        OrderRequest order = new OrderRequest(customerId, request.restaurantId(),
                request.lineItems().stream()
                        .map(line -> new OrderRequest.OrderLineItem(null, line.quantite(), line.idMenu())).toList(),
                new OrderRequest.DeliveryInfo(request.deliveryInfo().deliveryTime(), request.deliveryInfo().deliveryAdress()));
        return orders.create(order);
    }

    public OrderResponse getOrder(Long customerId, Long orderId) {
        customer(customerId);
        return ownedOrder(customerId, orderId);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(Long customerId) {
        customer(customerId);
        return orders.findByCustomer(customerId);
    }

    public OrderResponse cancelOrder(Long customerId, Long orderId) {
        customer(customerId);
        ownedOrder(customerId, orderId);
        return orders.cancel(orderId);
    }

    public PaymentResponse requestPayment(Long customerId, Long orderId, PaymentMethodRequest request) {
        customer(customerId);
        OrderResponse order = ownedOrder(customerId, orderId);
        List<MenuResponse> restaurantMenus = menus.findByRestaurant(order.restaurantId());
        BigDecimal total = order.lineItems().stream().map(line -> {
            MenuResponse menu = restaurantMenus.stream().filter(m -> m.id().equals(line.idMenu())).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Order menu " + line.idMenu() + " is no longer available"));
            return menu.prix().multiply(BigDecimal.valueOf(line.quantite()));
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
        return payments.request(new PaymentClient.PaymentRequest(orderId, customerId, total, request.method()));
    }

    public PaymentResponse getPayment(Long customerId, Long orderId) {
        customer(customerId);
        ownedOrder(customerId, orderId);
        return payments.getByOrder(orderId);
    }

    public DeliveryResponse trackDelivery(Long customerId, Long orderId) {
        customer(customerId);
        ownedOrder(customerId, orderId);
        return deliveries.getByOrder(orderId);
    }

    public DeliveryResponse confirmDelivery(Long customerId, Long orderId) {
        DeliveryResponse delivery = trackDelivery(customerId, orderId);
        if (!"PICKED_UP".equals(delivery.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Delivery can only be confirmed after pickup (current: " + delivery.status() + ")");
        }
        return deliveries.updateStatus(delivery.id(), "DELIVERED");
    }

    private OrderResponse ownedOrder(Long customerId, Long orderId) {
        OrderResponse order = orders.get(orderId);
        if (!customerId.equals(order.consumerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to this customer");
        }
        return order;
    }

    private Customer customer(Long id) {
        return customers.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found: " + id));
    }

    private CustomerResponse response(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getNom(), customer.getEmail(),
                customer.getTelephone(), customer.getAdresse());
    }
}
