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
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class ProductCreateControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/products";

	@Autowired
	private CategoryRepository categoryRepository;

	private static String createRequest(Long categoryId, String name, String description, String price,
		int initialStock) {
		return """
			{
				"categoryId": %d,
				"name": "%s",
				"description": "%s",
				"price": %s,
				"initialStock": %d
			}
			""".formatted(categoryId, name, description, price, initialStock);
	}

	@Test
	@DisplayName("[PD-03] 상품을 등록하면 판매 중 상태로 만든다.")
	void createProductWhenRequestIsValid() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(
			category.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			"3500000",
			100
		);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.hasPath("$.data.productId")
			.isLenientlyEqualTo("""
				{
					"data": {
						"categoryId": %d,
						"categoryName": "%s",
						"name": "그랜드 피아노",
						"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
						"price": 3500000,
						"status": "ON_SALE"
					}
				}
				""".formatted(category.getId(), category.getName()));
	}

	@Test
	@DisplayName("[PD-02] 상품명이 공백이면 등록에 실패한다.")
	void rejectProductWhenNameIsBlank() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(category.getId(), "  ", ProductFixture.PIANO_DESCRIPTION, "3500000", 100);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertFieldError(result, "name");
	}

	@Test
	@DisplayName("[PD-02] 상품명이 100자를 넘으면 등록에 실패한다.")
	void rejectProductWhenNameIsTooLong() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(
			category.getId(),
			"a".repeat(101),
			ProductFixture.PIANO_DESCRIPTION,
			"3500000",
			100
		);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertFieldError(result, "name");
	}

	@Test
	@DisplayName("[PD-08] 상품 설명이 5000자를 넘으면 등록에 실패한다.")
	void rejectProductWhenDescriptionIsTooLong() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(
			category.getId(),
			ProductFixture.PIANO_NAME,
			"a".repeat(5001),
			"3500000",
			100
		);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertFieldError(result, "description");

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].message",
				message -> assertThat(message).isEqualTo("상품 설명은 최대 5000자까지 가능합니다.")
			);
	}

	@Test
	@DisplayName("[PD-02] 가격이 0이면 등록에 실패한다.")
	void rejectProductWhenPriceIsZero() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(category.getId(), ProductFixture.PIANO_NAME, ProductFixture.PIANO_DESCRIPTION,
			"0", 100);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertFieldError(result, "price");
	}

	@Test
	@DisplayName("[ST-03] 초기 재고가 음수면 등록에 실패한다.")
	void rejectProductWhenInitialStockIsNegative() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(
			category.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			"3500000",
			-1
		);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertFieldError(result, "initialStock");
	}

	@Test
	@DisplayName("가격에 소수를 보내면 등록에 실패한다.")
	void rejectProductWhenPriceHasDecimal() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = createRequest(
			category.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			"3500000.5",
			100
		);

		// when
		MvcTestResult result = postProduct(request);

		// then
		assertProblemDetail(result, ErrorCode.COMMON_002);
	}

	private MvcTestResult postProduct(String request) {
		return mockMvcTester
			.post().uri(URL)
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();
	}
}
