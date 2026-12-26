package dev.hkoikoi.koimall.support.fixture;

import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;

public final class ProductFixture {

	public static final String PIANO_NAME = "그랜드 피아노";
	public static final String PIANO_DESCRIPTION = "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.";
	public static final Long PIANO_PRICE = 3_500_000L;

	public static final String TABLE_NAME = "그랜드 파티 테이블";
	public static final String TABLE_DESCRIPTION = "먹음직스러운 음식과 달콤한 과일들이 가득 올려져 있는 파티 테이블.";
	public static final Long TABLE_PRICE = 1_200_000L;

	public static final String SOFA_NAME = "클래식 소파";
	public static final String SOFA_DESCRIPTION = "위엄과 우아함이 동시에 느껴지는 소파. 부드러운 쿠션에 기대면 파티의 긴장을 풀 수 있다.";
	public static final Long SOFA_PRICE = 1_200_000L;

	public static final String ALBUM_NAME = "게헨나식 앨범";
	public static final String ALBUM_DESCRIPTION = "화려한 프레임에 장식된 앨범. 우아한 파티에도 빠지지 않는 중요한 아이템이다.";
	public static final Long ALBUM_PRICE = 80_000L;

	public static final String CART_NAME = "클래식 2단 카트";
	public static final String CART_DESCRIPTION = "오찬의 티타임과 저녁의 파티 모두에 어울리는 클래식 2단 카트. 항상 깨끗한 상태로 귀빈들을 기다린다.";
	public static final Long CART_PRICE = 450_000L;

	public static final String PHAISTOS_DISC_NAME = "온전한 파에스토스 원반";
	public static final String PHAISTOS_DISC_DESCRIPTION = "온전한 상태의 파에스토스 원반.";
	public static final Long PHAISTOS_DISC_PRICE = 900_000L;

	private ProductFixture() {
	}

	public static Product piano(Category category) {
		return Product.create(category, PIANO_NAME, PIANO_DESCRIPTION, PIANO_PRICE);
	}

	public static Product table(Category category) {
		return Product.create(category, TABLE_NAME, TABLE_DESCRIPTION, TABLE_PRICE);
	}

	public static Product sofa(Category category) {
		return Product.create(category, SOFA_NAME, SOFA_DESCRIPTION, SOFA_PRICE);
	}

	public static Product album(Category category) {
		return Product.create(category, ALBUM_NAME, ALBUM_DESCRIPTION, ALBUM_PRICE);
	}

	public static Product cart(Category category) {
		return Product.create(category, CART_NAME, CART_DESCRIPTION, CART_PRICE);
	}

	public static Product phaistosDisc(Category category) {
		return Product.create(category, PHAISTOS_DISC_NAME, PHAISTOS_DISC_DESCRIPTION, PHAISTOS_DISC_PRICE);
	}
}
