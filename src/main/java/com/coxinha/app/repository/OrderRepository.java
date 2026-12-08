package com.coxinha.app.repository;

import com.coxinha.app.model.Order;
import com.coxinha.app.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByOrderByIdDesc();

    List<Order> findByStatusOrderByIdDesc(OrderStatus status);
}
