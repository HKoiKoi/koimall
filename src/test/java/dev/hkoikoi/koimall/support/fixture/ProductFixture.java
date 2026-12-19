package dev.hkoikoi.koimall.support.fixture;

import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;

public final class ProductFixture {

	public static final String NAME = "그랜드 피아노";
	public static final String DESCRIPTION = "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.";
	public static final Long PRICE = 3_500_000L;

	private ProductFixture() {
	}

	public static Product product(Category category) {
		return Product.create(category, NAME, DESCRIPTION, PRICE);
	}
}
