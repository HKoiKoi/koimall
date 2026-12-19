package dev.hkoikoi.koimall.domain.stock.dto;

import dev.hkoikoi.koimall.domain.stock.entity.Stock;

public record StockResponse(

	Long productId,
	int quantity
) {

	public static StockResponse from(Stock stock) {
		return new StockResponse(stock.getProductId(), stock.getQuantity());
	}
}
