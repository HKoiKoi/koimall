package dev.hkoikoi.koimall.support.fixture;

import dev.hkoikoi.koimall.domain.product.entity.Category;

public final class CategoryFixture {

	public static final String FURNITURE_CATEGORY_NAME = "가구";
	public static final String OOPARTS_CATEGORY_NAME = "오파츠";

	private CategoryFixture() {
	}

	public static Category furniture() {
		return Category.create(FURNITURE_CATEGORY_NAME);
	}

	public static Category ooparts() {
		return Category.create(OOPARTS_CATEGORY_NAME);
	}
}
