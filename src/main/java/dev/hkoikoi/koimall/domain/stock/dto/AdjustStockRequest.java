package dev.hkoikoi.koimall.domain.stock.dto;

import jakarta.validation.constraints.NotNull;

public record AdjustStockRequest(

	@NotNull(message = "재고 조정 수량은 필수입니다.")
	Integer delta
) {
}
