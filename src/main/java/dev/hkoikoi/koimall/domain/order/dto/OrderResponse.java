package dev.hkoikoi.koimall.domain.order.dto;

import java.time.Instant;
import java.util.List;

import dev.hkoikoi.koimall.domain.order.entity.Order;
import dev.hkoikoi.koimall.domain.order.entity.OrderStatus;

public record OrderResponse(

	Long orderId,
	OrderStatus status,
	Long totalPrice,
	List<OrderItemResponse> items,
	Instant createdAt
) {

	public static OrderResponse from(Order order) {
		return new OrderResponse(
			order.getId(),
			order.getStatus(),
			order.getTotalPrice(),
			order.getItems().stream()
				.map(OrderItemResponse::from)
				.toList(),
			order.getCreatedAt()
		);
	}
}
