package dev.hkoikoi.koimall.domain.product.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
public class ProductListControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/products";

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("파라미터가 없으면 첫 페이지를 최신순으로 반환한다.")
	void returnProductListWhenNoParameterIsSent() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Category ooparts = categoryRepository.save(CategoryFixture.ooparts());
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));
		Product sofa = productRepository.save(ProductFixture.sofa(furniture));
		Product cart = productRepository.save(ProductFixture.cart(furniture));
		Product phaistosDisc = productRepository.save(ProductFixture.phaistosDisc(ooparts));

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.page", page -> assertThat(page).isEqualTo(0))
			.hasPathSatisfying("$.data.size", size -> assertThat(size).isEqualTo(20))
			.hasPathSatisfying("$.data.totalElements", total -> assertThat(total).isEqualTo(5))
			.doesNotHavePath("$.data.content[0].description");

		assertThat(result)
			.bodyJson()
			.extractingPath("$.data.content[*].productId")
			.asArray()
			.containsExactly(
				phaistosDisc.getId().intValue(),
				cart.getId().intValue(),
				sofa.getId().intValue(),
				table.getId().intValue(),
				piano.getId().intValue()
			);
	}

	@Test
	@DisplayName("검색어가 공백뿐이면 검색 조건 없이 반환한다.")
	void returnAllProductsWhenKeywordIsBlank() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Category ooparts = categoryRepository.save(CategoryFixture.ooparts());
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		Product table = productRepository.save(ProductFixture.table(furniture));
		Product sofa = productRepository.save(ProductFixture.sofa(furniture));
		Product cart = productRepository.save(ProductFixture.cart(furniture));
		productRepository.save(ProductFixture.phaistosDisc(ooparts));

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.param("categoryId", String.valueOf(furniture.getId()))
			.param("keyword", "   ")
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.totalElements", total -> assertThat(total).isEqualTo(4));

		assertThat(result)
			.bodyJson()
			.extractingPath("$.data.content[*].productId")
			.asArray()
			.containsExactly(
				cart.getId().intValue(),
				sofa.getId().intValue(),
				table.getId().intValue(),
				piano.getId().intValue()
			);
	}

	@Test
	@DisplayName("검색어의 앞뒤 공백을 제거하고 검색한다.")
	void trimKeywordWhenKeywordHasSpaces() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		Product piano = productRepository.save(ProductFixture.piano(furniture));
		productRepository.save(ProductFixture.table(furniture));

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.param("keyword", "   피아노   ")
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.totalElements", total -> assertThat(total).isEqualTo(1));

		assertThat(result)
			.bodyJson()
			.extractingPath("$.data.content[*].productId")
			.asArray()
			.containsExactly(
				piano.getId().intValue()
			);
	}

	@Test
	@DisplayName("허용하지 않는 정렬 값이면 거부한다.")
	void rejectRequestWhenSortIsUnknown() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.param("sort", "unknown")
			.exchange();

		// then
		assertFieldError(result, "sort");
	}

	@ValueSource(ints = {0, 101})
	@ParameterizedTest
	@DisplayName("페이지 크기가 범위를 벗어나면 거부한다.")
	void rejectRequestWhenSizeIsOutOfRange(int size) {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.param("size", String.valueOf(size))
			.exchange();

		// then
		assertFieldError(result, "size");
	}

	@Test
	@DisplayName("page가 아주 커도 빈 목록을 반환한다.")
	void returnEmptyContentWhenPageExceedsLastPage() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		productRepository.save(ProductFixture.piano(furniture));

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.param("page", String.valueOf(Integer.MAX_VALUE))
			.param("size", String.valueOf(100))
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.content", content -> assertThat(content).asArray().isEmpty())
			.hasPathSatisfying("$.data.page", page -> assertThat(page).isEqualTo(Integer.MAX_VALUE))
			.hasPathSatisfying("$.data.size", size -> assertThat(size).isEqualTo(100))
			.hasPathSatisfying("$.data.totalElements", total -> assertThat(total).isEqualTo(1))
			.hasPathSatisfying("$.data.totalPages", total -> assertThat(total).isEqualTo(1));
	}
}
