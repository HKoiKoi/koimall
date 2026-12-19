package dev.hkoikoi.koimall.domain.stock.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

@Transactional
class StockServiceTests extends IntegrationTestSupport {

	private static final Long PRODUCT_ID = 1L;

	@Autowired
	private StockService stockService;

	@Autowired
	private StockRepository stockRepository;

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
		Throwable throwable = catchThrowable(() -> stockService.createStock(PRODUCT_ID, quantity));

		// then
		assertThat(throwable)
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("uk_stocks_product_id");
	}
}
