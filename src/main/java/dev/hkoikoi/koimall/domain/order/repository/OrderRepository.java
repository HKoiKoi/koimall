package dev.hkoikoi.koimall.domain.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import dev.hkoikoi.koimall.domain.order.entity.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
}
