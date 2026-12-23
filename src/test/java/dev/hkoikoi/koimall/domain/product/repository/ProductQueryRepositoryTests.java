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
}