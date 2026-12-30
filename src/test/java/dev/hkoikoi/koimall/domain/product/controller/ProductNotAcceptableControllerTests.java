package dev.hkoikoi.koimall.domain.product.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

// 406을 응답하는 요청이 데이터를 바꾸지 않는지 확인한다.
// 서비스가 커밋한 결과를 확인해야 하므로 @Transactional을 붙이지 않는다.
class ProductNotAcceptableControllerTests extends IntegrationTestSupport {

	private static final String CATEGORY_URL = "/api/v1/categories";
	private static final String PRODUCT_URL = "/api/v1/products";
	private static final int QUANTITY = 10;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private StockRepository stockRepository;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 카테고리를 등록하지 않는다.")
	void rejectCategoryCreationWhenAcceptIsUnsupported() {

		// given
		String request = """
			{"name": "의류"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(CATEGORY_URL)
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(categoryRepository.count()).isZero();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 카테고리 이름을 바꾸지 않는다.")
	void rejectCategoryUpdateWhenAcceptIsUnsupported() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = """
			{"name": "잡화"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(CATEGORY_URL + "/" + category.getId())
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(categoryRepository.findById(category.getId()).orElseThrow().getName())
			.isEqualTo(CategoryFixture.FURNITURE_CATEGORY_NAME);
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 상품과 재고를 만들지 않는다.")
	void rejectProductCreationWhenAcceptIsUnsupported() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		String request = """
			{"categoryId": %d, "name": "의자", "price": 1000, "initialStock": 1}
			""".formatted(category.getId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(PRODUCT_URL)
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(productRepository.count()).isZero();
		assertThat(stockRepository.count()).isZero();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 상품을 수정하지 않는다.")
	void rejectProductUpdateWhenAcceptIsUnsupported() {

		// given
		Product product = saveProduct();
		String request = """
			{"name": "의자"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(PRODUCT_URL + "/" + product.getId())
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(productRepository.findById(product.getId()).orElseThrow().getName())
			.isEqualTo(ProductFixture.PIANO_NAME);
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 판매를 중지하지 않는다.")
	void rejectProductStopWhenAcceptIsUnsupported() {

		// given
		Product product = saveProduct();

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(PRODUCT_URL + "/" + product.getId() + "/stop")
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(productRepository.findById(product.getId()).orElseThrow().getStatus())
			.isEqualTo(ProductStatus.ON_SALE);
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 재고를 조정하지 않는다.")
	void rejectStockAdjustmentWhenAcceptIsUnsupported() {

		// given
		Product product = saveProduct();
		stockRepository.save(Stock.create(product.getId(), QUANTITY));
		String request = """
			{"delta": 5}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(PRODUCT_URL + "/" + product.getId() + "/stock")
			.header(HttpHeaders.AUTHORIZATION, adminAuthorization())
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(stockRepository.findByProductId(product.getId()).orElseThrow().getQuantity())
			.isEqualTo(QUANTITY);
	}

	@Test
	@DisplayName("Accept가 application/problem+json이면 요청을 처리한다.")
	void acceptRequestWhenAcceptIsProblemJson() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(CATEGORY_URL)
			.accept(MediaType.APPLICATION_PROBLEM_JSON)
			.exchange();

		// then
		assertThat(result).hasStatus(HttpStatus.OK);
	}

	private Product saveProduct() {

		Category category = categoryRepository.save(CategoryFixture.furniture());

		return productRepository.save(ProductFixture.piano(category));
	}
}
