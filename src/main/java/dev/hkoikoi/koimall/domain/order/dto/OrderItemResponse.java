package dev.hkoikoi.koimall.domain.order.dto;

import dev.hkoikoi.koimall.domain.order.entity.OrderItem;

public record OrderItemResponse(

	Long productId,
	String productName,
	Long orderPrice,
	Integer quantity
) {

	public static OrderItemResponse from(OrderItem item) {
		return new OrderItemResponse(
			item.getProductId(),
			item.getProductName(),
			item.getOrderPrice(),
			item.getQuantity()
		);
	}
}
