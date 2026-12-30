package dev.hkoikoi.koimall.domain.product.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class ProductControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/products";

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("가격만 보내도 상품을 수정한다.")
	void updateProductWhenOnlyPriceIsSent() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		Product product = productRepository.save(ProductFixture.piano(category));

		String updateRequest = """
			{
				"price": 4000000
			}
			""";

		// when
		MvcTestResult result = patchProduct(product, updateRequest);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.price",
				price -> assertThat(price).isEqualTo(4000000)
			);
	}

	@Test
	@DisplayName("[PD-08] 상품 설명이 5000자를 넘으면 수정에 실패한다.")
	void rejectProductUpdateWhenDescriptionIsTooLong() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		Product product = productRepository.save(ProductFixture.piano(category));

		String updateRequest = """
			{
				"description": "%s"
			}
			""".formatted("a".repeat(5001));

		// when
		MvcTestResult result = patchProduct(product, updateRequest);

		// then
		assertFieldError(result, "description");

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].message",
				message -> assertThat(message).isEqualTo("상품 설명은 최대 5000자까지 가능합니다.")
			);
	}

	@Test
	@DisplayName("상품을 조회하면 상품 정보를 반환한다.")
	void returnProductWhenProductExists() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		Product product = productRepository.save(ProductFixture.piano(category));

		// when
		MvcTestResult result = getProduct(String.valueOf(product.getId()));

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.isLenientlyEqualTo("""
				{
					"data": {
						"productId": %d,
						"categoryId": %d,
						"categoryName": "%s",
						"name": "%s",
						"description": "%s",
						"price": %d,
						"status": "ON_SALE"
					}
				}
				""".formatted(
				product.getId(),
				category.getId(),
				category.getName(),
				ProductFixture.PIANO_NAME,
				ProductFixture.PIANO_DESCRIPTION,
				ProductFixture.PIANO_PRICE
			));
	}

	@Test
	@DisplayName("없는 상품을 조회하면 404로 응답한다.")
	void rejectQueryWhenProductIsMissing() {

		// when
		MvcTestResult result = getProduct("999");

		// then
		assertProblemDetail(result, ErrorCode.PRODUCT_001);
	}

	@Test
	@DisplayName("판매 중지를 요청하면 중지 상태를 반환한다.")
	void updateStatusWhenStopIsRequested() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		Product product = productRepository.save(ProductFixture.piano(category));

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL + "/" + product.getId() + "/stop")
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.contentType(MediaType.APPLICATION_JSON)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.status",
				status -> assertThat(status).isEqualTo(ProductStatus.STOPPED.name())
			);
	}

	private MvcTestResult getProduct(String productId) {
		return mockMvcTester
			.get().uri(URL + "/" + productId)
			.exchange();
	}

	private MvcTestResult patchProduct(Product product, String updateRequest) {
		return mockMvcTester
			.patch().uri(URL + "/" + product.getId())
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.contentType(MediaType.APPLICATION_JSON)
			.content(updateRequest)
			.exchange();
	}
}
