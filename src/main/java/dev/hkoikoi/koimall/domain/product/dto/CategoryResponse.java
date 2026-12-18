package dev.hkoikoi.koimall.domain.product.dto;

import dev.hkoikoi.koimall.domain.product.entity.Category;

public record CategoryResponse(

	Long categoryId,
	String name
) {

	public static CategoryResponse from(Category category) {
		return new CategoryResponse(
			category.getId(),
			category.getName()
		);
	}
}
