package dev.hkoikoi.koimall.domain.product.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;

@Transactional
class ProductCreateControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/products";

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("[PD-03] 상품을 등록하면 판매 중 상태로 만든다.")
	void createProductWhenRequestIsValid() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "그랜드 피아노",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 3500000,
				"initialStock": 100
			}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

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
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "  ",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 3500000,
				"initialStock": 100
			}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("name")
			);
	}

	@Test
	@DisplayName("[PD-02] 상품명이 100자를 넘으면 등록에 실패한다.")
	void rejectProductWhenNameIsTooLong() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "%s",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 3500000,
				"initialStock": 100
			}
			""".formatted(category.getId(), "a".repeat(101));

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("name")
			);
	}

	@Test
	@DisplayName("[PD-08] 상품 설명이 5000자를 넘으면 등록에 실패한다.")
	void rejectProductWhenDescriptionIsTooLong() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "그랜드 피아노",
				"description": "%s",
				"price": 3500000,
				"initialStock": 100
			}
			""".formatted(category.getId(), "a".repeat(5001));

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("description")
			)
			.hasPathSatisfying("$.errors[0].message",
				message -> assertThat(message).isEqualTo("상품 설명은 최대 5000자까지 가능합니다.")
			);
	}

	@Test
	@DisplayName("[PD-02] 가격이 0이면 등록에 실패한다.")
	void rejectProductWhenPriceIsZero() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "그랜드 피아노",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 0,
				"initialStock": 100
			}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("price")
			);
	}

	@Test
	@DisplayName("[ST-03] 초기 재고가 음수면 등록에 실패한다.")
	void rejectProductWhenInitialStockIsNegative() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "그랜드 피아노",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 3500000,
				"initialStock": -1
			}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("initialStock")
			);
	}

	@Test
	@DisplayName("가격에 소수를 보내면 등록에 실패한다.")
	void rejectProductWhenPriceHasDecimal() {

		// given
		Category category = categoryRepository.save(CategoryFixture.category());
		String request = """
			{
				"categoryId": %d,
				"name": "그랜드 피아노",
				"description": "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
				"price": 39000.5,
				"initialStock": 100
			}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_002);
	}
}
