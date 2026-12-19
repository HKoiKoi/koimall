package dev.hkoikoi.koimall.support.fixture;

import dev.hkoikoi.koimall.domain.product.entity.Category;

public final class CategoryFixture {

	private CategoryFixture() {
	}

	public static Category category() {
		return Category.create("가구");
	}
}
