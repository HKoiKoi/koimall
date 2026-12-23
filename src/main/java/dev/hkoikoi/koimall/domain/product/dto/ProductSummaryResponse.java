package dev.hkoikoi.koimall.domain.product.dto;

public record ProductSummaryResponse(

	Long productId,
	Long categoryId,
	String categoryName,
	String name,
	Long price
) {
}
