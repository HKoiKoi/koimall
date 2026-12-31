package dev.hkoikoi.koimall.domain.order.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CreateOrderRequest(

	List<@NotNull(message = "주문 항목은 필수입니다.") @Valid CreateOrderItemRequest> items
) {
}
