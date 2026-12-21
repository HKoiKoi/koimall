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
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class ProductStockControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/products/{productId}/stock";
	private static final Long MISSING_PRODUCT_ID = 999L;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("상품의 재고를 조회하면 상품 ID와 수량을 반환한다.")
	void returnStockWhenProductExists() {

		// given
		Product product = createProductWithStock(100);

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL, product.getId())
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.isLenientlyEqualTo("""
				{
					"data": {
						"productId": %d,
						"quantity": %d
					}
				}
				""".formatted(product.getId(), 100));
	}

	@Test
	@DisplayName("[ST-04] 증감량으로 재고를 조정하면 바뀐 수량을 반환한다.")
	void returnAdjustedStockWhenDeltaIsValid() {

		// given
		Product product = createProductWithStock(100);
		String adjustmentRequest = """
			{
				"delta": -50
			}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL, product.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(adjustmentRequest)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.isLenientlyEqualTo("""
				{
					"data": {
						"productId": %d,
						"quantity": %d
					}
				}
				""".formatted(product.getId(), 50));
	}

	@Test
	@DisplayName("없는 상품의 재고를 조회하면 실패한다.")
	void rejectStockQueryWhenProductDoesNotExist() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL, MISSING_PRODUCT_ID)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.PRODUCT_001);
	}

	@Test
	@DisplayName("없는 상품의 재고를 조정하면 실패한다.")
	void rejectAdjustmentWhenProductDoesNotExist() {

		// given
		String adjustmentRequest = """
			{
				"delta": -50
			}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL, MISSING_PRODUCT_ID)
			.contentType(MediaType.APPLICATION_JSON)
			.content(adjustmentRequest)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.PRODUCT_001);
	}

	@Test
	@DisplayName("증감량이 없으면 재고 조정에 실패한다.")
	void rejectAdjustmentWhenDeltaIsMissing() {

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL, MISSING_PRODUCT_ID)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);
		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("delta")
			);
	}

	@Test
	@DisplayName("[ST-04] 조정 결과가 음수면 재고 조정에 실패한다.")
	void rejectAdjustmentWhenResultIsNegative() {

		// given
		Product product = createProductWithStock(100);
		String adjustmentRequest = """
			{
				"delta": -150
			}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL, product.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(adjustmentRequest)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.STOCK_002);
		assertThat(stockRepository.findByProductId(product.getId()).orElseThrow().getQuantity())
			.isEqualTo(100);
	}

	private Product createProductWithStock(int initialStock) {

		Category category = categoryRepository.save(CategoryFixture.category());
		Product product = productRepository.save(ProductFixture.product(category));
		stockRepository.save(Stock.create(product.getId(), initialStock));

		return product;
	}
}
