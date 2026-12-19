package dev.hkoikoi.koimall.domain.product.dto;

import java.time.Instant;

import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;

public record ProductResponse(

	Long productId,
	Long categoryId,
	String categoryName,
	String name,
	String description,
	Long price,
	ProductStatus status,
	Instant createdAt,
	Instant updatedAt
) {

	public static ProductResponse from(Product product) {

		Category category = product.getCategory();
		
		return new ProductResponse(
			product.getId(),
			category.getId(),
			category.getName(),
			product.getName(),
			product.getDescription(),
			product.getPrice(),
			product.getStatus(),
			product.getCreatedAt(),
			product.getUpdatedAt()
		);
	}
}
