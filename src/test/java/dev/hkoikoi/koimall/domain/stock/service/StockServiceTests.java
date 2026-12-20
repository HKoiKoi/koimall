package dev.hkoikoi.koimall.domain.stock.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;

@Transactional
class StockServiceTests extends IntegrationTestSupport {

	private static final Long PRODUCT_ID = 1L;

	@Autowired
	private StockService stockService;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private EntityManager entityManager;

	private static void assertStockNotFound(Throwable thrown) {
		assertThat(thrown)
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("productId=" + PRODUCT_ID);
	}

	@Test
	@DisplayName("[ST-01] 수량이 1 이상이면 상품의 재고를 만든다.")
	void createStockWhenQuantityIsPositive() {

		// given
		int quantity = 100;

		// when
		stockService.createStock(PRODUCT_ID, quantity);

		// then
		Stock stock = stockRepository.findByProductId(PRODUCT_ID).orElseThrow();
		assertThat(stock.getQuantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-03] 초기 수량이 0이면 재고를 만든다.")
	void acceptStockWhenQuantityIsZero() {

		// given
		int quantity = 0;

		// when
		stockService.createStock(PRODUCT_ID, quantity);

		// then
		Stock stock = stockRepository.findByProductId(PRODUCT_ID).orElseThrow();
		assertThat(stock.getQuantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-01] 이미 재고가 있는 상품이면 생성이 실패한다.")
	void rejectStockWhenProductAlreadyHasStock() {

		// given
		int quantity = 100;
		stockService.createStock(PRODUCT_ID, quantity);

		// when
		Throwable thrown = catchThrowable(() -> stockService.createStock(PRODUCT_ID, quantity));

		// then
		assertThat(thrown)
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("uk_stocks_product_id");
	}

	@Test
	@DisplayName("재고가 있는 상품이면 상품 ID와 수량을 반환한다.")
	void returnStockWhenProductHasStock() {

		// given
		int quantity = 100;
		stockService.createStock(PRODUCT_ID, quantity);

		// when
		StockResponse response = stockService.getStock(PRODUCT_ID);

		// then
		assertThat(response.productId()).isEqualTo(PRODUCT_ID);
		assertThat(response.quantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조회하면 실패한다.")
	void rejectGetStockWhenStockDoesNotExist() {

		// when
		Throwable thrown = catchThrowable(() -> stockService.getStock(PRODUCT_ID));

		// then
		assertStockNotFound(thrown);
	}

	@Test
	@DisplayName("[ST-04] 증감량으로 조정하면 바뀐 수량을 저장한다.")
	void returnAdjustedStockWhenDeltaIsApplied() {

		// given
		int quantity = 100;
		stockService.createStock(PRODUCT_ID, quantity);
		int delta = 10;

		// when
		StockResponse response = stockService.adjustStock(PRODUCT_ID, new AdjustStockRequest(delta));

		// then
		assertThat(response.quantity()).isEqualTo(quantity + delta);
		assertThat(findSavedQuantity()).isEqualTo(quantity + delta);
	}

	@Test
	@DisplayName("[ST-04] 조정 결과가 음수면 수량을 바꾸지 않고 실패한다.")
	void rejectAdjustStockWhenResultIsNegative() {

		// given
		int quantity = 100;
		stockService.createStock(PRODUCT_ID, quantity);
		int delta = -200;

		// when
		Throwable thrown = catchThrowable(() -> stockService.adjustStock(PRODUCT_ID, new AdjustStockRequest(delta)));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_002);
		assertThat(findSavedQuantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조정하면 실패한다.")
	void rejectAdjustStockWhenStockDoesNotExist() {

		// when
		Throwable thrown = catchThrowable(() -> stockService.adjustStock(PRODUCT_ID, new AdjustStockRequest(10)));

		// then
		assertStockNotFound(thrown);
	}

	private int findSavedQuantity() {

		entityManager.flush();
		entityManager.clear();

		return stockRepository.findByProductId(PRODUCT_ID).orElseThrow().getQuantity();
	}
}
