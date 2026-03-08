package com.ecommerce.cqrs.command.repository;

import com.ecommerce.cqrs.command.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
