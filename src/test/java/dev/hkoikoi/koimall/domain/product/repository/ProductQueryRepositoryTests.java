package dev.hkoikoi.koimall.domain.product.repository;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.product.dto.ProductSort;
import dev.hkoikoi.koimall.domain.product.dto.ProductSummaryResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class ProductQueryRepositoryTests extends IntegrationTestSupport {

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@Test
	@DisplayName("[PD-05] 목록에는 판매 중인 상품만 나온다.")
	void returnOnlyOnSaleProductsWhenSearching() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		Product piano = productRepository.save(ProductFixture.piano(category));
		Product table = productRepository.save(ProductFixture.table(category));
		table.stop();

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			null,
			null,
			ProductSort.latest,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId).containsExactly(piano.getId());
		assertThat(result.getContent()).extracting(ProductSummaryResponse::name)
			.containsExactly(ProductFixture.PIANO_NAME);
		assertThat(result.getTotalElements()).isEqualTo(1);
	}

	@Test
	@DisplayName("카테고리 ID를 보내면 그 카테고리의 상품만 세고 반환한다.")
	void filterByCategoryWhenCategoryIdIsGiven() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Category ooparts = categoryRepository.save(CategoryFixture.ooparts());
		productRepository.save(ProductFixture.piano(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));
		productRepository.save(ProductFixture.phaistosDisc(ooparts));

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId(),
			null,
			ProductSort.latest,
			PageRequest.of(0, 1)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId).containsExactly(table.getId());
		assertThat(result.getTotalElements()).isEqualTo(2);
	}

	@Test
	@DisplayName("낮은 가격순은 가격이 같으면 상품 ID 내림차순이다.")
	void sortByPriceAscendingWhenSortIsPriceAsc() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Product album = productRepository.save(ProductFixture.album(furniture));
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));
		Product sofa = productRepository.save(ProductFixture.sofa(furniture));

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId(),
			null,
			ProductSort.priceAsc,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId)
			.containsExactly(album.getId(), sofa.getId(), table.getId(), piano.getId());
		assertThat(result.getTotalElements()).isEqualTo(4);
	}

	@Test
	@DisplayName("높은 가격순은 가격이 같으면 상품 ID 내림차순이다.")
	void sortByPriceDescendingWhenSortIsPriceDesc() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Product sofa = productRepository.save(ProductFixture.sofa(furniture));
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));
		Product album = productRepository.save(ProductFixture.album(furniture));

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId(),
			null,
			ProductSort.priceDesc,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId)
			.containsExactly(piano.getId(), table.getId(), sofa.getId(), album.getId());
		assertThat(result.getTotalElements()).isEqualTo(4);
	}

	@Test
	@DisplayName("최신순은 상품 ID 내림차순이다.")
	void sortByIdDescendingWhenSortIsLatest() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		Product album = productRepository.save(ProductFixture.album(furniture));
		Product cart = productRepository.save(ProductFixture.cart(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId(),
			null,
			ProductSort.latest,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId)
			.containsExactly(table.getId(), cart.getId(), album.getId(), piano.getId());
		assertThat(result.getTotalElements()).isEqualTo(4);
	}

	@Test
	@DisplayName("검색어는 영문 대소문자를 구분하지 않는다.")
	void matchNameIgnoringCaseWhenKeywordIsGiven() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		productRepository.save(ProductFixture.piano(furniture));
		Product flag = productRepository.save(
			Product.create(
				furniture,
				"Gehenna Grand Flag",
				"A grand flag that showcases Gehenna's grandeur. A must-have for formal occasions.",
				500_000L
			)
		);

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId(),
			"FLAG",
			ProductSort.latest,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).extracting(ProductSummaryResponse::productId).containsExactly(flag.getId());
		assertThat(result.getTotalElements()).isEqualTo(1);
	}

	@Test
	@DisplayName("검색어의 %와 _는 일반 문자로 검색한다.")
	void matchWildcardsLiterallyWhenKeywordHasThem() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		productRepository.save(ProductFixture.piano(furniture));
		Product flag = productRepository.save(
			Product.create(
				furniture,
				"Gehenna Grand Flag%",
				"A grand flag that showcases Gehenna's grandeur. A must-have for formal occasions.",
				500_000L
			)
		);
		Product planter = productRepository.save(
			Product.create(
				furniture,
				"Marble_Planter",
				"A marble planter filled with fresh greenery, offering both elegance and a refreshing touch.",
				300_000L
			)
		);

		// when
		Page<ProductSummaryResponse> result1 = productQueryRepository.search(
			furniture.getId(),
			"%",
			ProductSort.latest,
			PageRequest.of(0, 20)
		);
		Page<ProductSummaryResponse> result2 = productQueryRepository.search(
			furniture.getId(),
			"_",
			ProductSort.latest,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result1.getContent()).extracting(ProductSummaryResponse::productId).containsExactly(flag.getId());
		assertThat(result1.getTotalElements()).isEqualTo(1);
		assertThat(result2.getContent()).extracting(ProductSummaryResponse::productId).containsExactly(planter.getId());
		assertThat(result2.getTotalElements()).isEqualTo(1);
	}

	@Test
	@DisplayName("없는 카테고리 ID를 보내면 빈 목록을 반환한다.")
	void returnEmptyPageWhenCategoryDoesNotExist() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		productRepository.save(ProductFixture.album(furniture));
		productRepository.save(ProductFixture.piano(furniture));

		// when
		Page<ProductSummaryResponse> result = productQueryRepository.search(
			furniture.getId() + 1,
			null,
			ProductSort.latest,
			PageRequest.of(0, 20)
		);

		// then
		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalElements()).isZero();
	}
}