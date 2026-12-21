package dev.hkoikoi.koimall.domain.stock.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 롤백 여부와 커밋 결과를 확인하기 위해 @Transactional 붙이지 않음.
class StockServiceIntegrationTests extends IntegrationTestSupport {

	private static final Long FIRST_PRODUCT_ID = 1L;
	private static final Long SECOND_PRODUCT_ID = 2L;

	@Autowired
	private StockService stockService;

	@Autowired
	private StockRepository stockRepository;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("[ST-01] 수량이 1 이상이면 상품의 재고를 만든다.")
	void createStockWhenQuantityIsPositive() {

		// given
		int quantity = 100;

		// when
		stockService.createStock(FIRST_PRODUCT_ID, quantity);

		// then
		Stock stock = stockRepository.findByProductId(FIRST_PRODUCT_ID).orElseThrow();
		assertThat(stock.getQuantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-03] 초기 수량이 0이면 재고를 만든다.")
	void acceptStockWhenQuantityIsZero() {

		// given
		int quantity = 0;

		// when
		stockService.createStock(FIRST_PRODUCT_ID, quantity);

		// then
		Stock stock = stockRepository.findByProductId(FIRST_PRODUCT_ID).orElseThrow();
		assertThat(stock.getQuantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-01] 이미 재고가 있는 상품이면 생성이 실패한다.")
	void rejectStockWhenProductAlreadyHasStock() {

		// given
		int quantity = 100;
		stockService.createStock(FIRST_PRODUCT_ID, quantity);

		// when
		Throwable thrown = catchThrowable(() -> stockService.createStock(FIRST_PRODUCT_ID, quantity));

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
		stockService.createStock(FIRST_PRODUCT_ID, quantity);

		// when
		StockResponse response = stockService.getStock(FIRST_PRODUCT_ID);

		// then
		assertThat(response.productId()).isEqualTo(FIRST_PRODUCT_ID);
		assertThat(response.quantity()).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-04] 증감량으로 조정하면 바뀐 수량을 저장한다.")
	void returnAdjustedStockWhenDeltaIsApplied() {

		// given
		int quantity = 100;
		stockService.createStock(FIRST_PRODUCT_ID, quantity);
		int delta = 10;

		// when
		StockResponse response = stockService.adjustStock(FIRST_PRODUCT_ID, new AdjustStockRequest(delta));

		// then
		assertThat(response.quantity()).isEqualTo(quantity + delta);
		assertThat(findSavedQuantity(FIRST_PRODUCT_ID)).isEqualTo(quantity + delta);
	}

	@Test
	@DisplayName("[ST-04] 조정 결과가 음수면 수량을 바꾸지 않고 실패한다.")
	void rejectAdjustStockWhenResultIsNegative() {

		// given
		int quantity = 100;
		stockService.createStock(FIRST_PRODUCT_ID, quantity);
		int delta = -200;

		// when
		Throwable thrown = catchThrowable(
			() -> stockService.adjustStock(FIRST_PRODUCT_ID, new AdjustStockRequest(delta)));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_002);
		assertThat(findSavedQuantity(FIRST_PRODUCT_ID)).isEqualTo(quantity);
	}

	@Test
	@DisplayName("[ST-05] 여러 상품의 재고를 각 요청 수량만큼 차감한다.")
	void decreaseStocksWhenAllStocksAreSufficient() {

		// given
		stockService.createStock(FIRST_PRODUCT_ID, 10);
		stockService.createStock(SECOND_PRODUCT_ID, 20);

		List<StockQuantity> items = List.of(
			new StockQuantity(FIRST_PRODUCT_ID, 3),
			new StockQuantity(SECOND_PRODUCT_ID, 7)
		);

		// when
		stockService.decreaseStocks(items);

		// then
		assertThat(findSavedQuantity(FIRST_PRODUCT_ID)).isEqualTo(7);
		assertThat(findSavedQuantity(SECOND_PRODUCT_ID)).isEqualTo(13);
	}

	@Test
	@DisplayName("[ST-05] 한 상품이라도 부족하면 모두 차감하지 않는다.")
	void rejectAllDecreaseWhenAnyStockIsInsufficient() {

		// given
		stockService.createStock(FIRST_PRODUCT_ID, 10);
		stockService.createStock(SECOND_PRODUCT_ID, 20);

		List<StockQuantity> items = List.of(
			new StockQuantity(FIRST_PRODUCT_ID, 3),
			new StockQuantity(SECOND_PRODUCT_ID, 21)
		);

		// when
		Throwable thrown = catchThrowable(() -> stockService.decreaseStocks(items));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_001);
		assertThat(findSavedQuantity(FIRST_PRODUCT_ID)).isEqualTo(10);
		assertThat(findSavedQuantity(SECOND_PRODUCT_ID)).isEqualTo(20);
	}

	@Test
	@DisplayName("[ST-06] 여러 상품의 재고를 각 요청 수량만큼 복원한다.")
	void restoreStocksWhenQuantitiesArePositive() {

		// given
		stockService.createStock(FIRST_PRODUCT_ID, 7);
		stockService.createStock(SECOND_PRODUCT_ID, 13);

		List<StockQuantity> items = List.of(
			new StockQuantity(FIRST_PRODUCT_ID, 3),
			new StockQuantity(SECOND_PRODUCT_ID, 7)
		);

		// when
		stockService.restoreStocks(items);

		// then
		assertThat(findSavedQuantity(FIRST_PRODUCT_ID)).isEqualTo(10);
		assertThat(findSavedQuantity(SECOND_PRODUCT_ID)).isEqualTo(20);
	}

	private int findSavedQuantity(Long productId) {
		return stockRepository.findByProductId(productId).orElseThrow().getQuantity();
	}
}
