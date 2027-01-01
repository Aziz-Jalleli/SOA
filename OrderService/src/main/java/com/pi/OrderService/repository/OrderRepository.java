package com.pi.OrderService.repository;

import com.pi.OrderService.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findAllByConsumerIdOrderByIdDesc(Long consumerId);
}
