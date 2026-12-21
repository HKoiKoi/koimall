package dev.hkoikoi.koimall.domain.stock.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;

@ExtendWith(MockitoExtension.class)
class StockServiceTests {

	private static final Long FIRST_PRODUCT_ID = 1L;
	private static final Long SECOND_PRODUCT_ID = 2L;
	private static final Long THIRD_PRODUCT_ID = 3L;

	@Mock
	private StockRepository stockRepository;

	@InjectMocks
	private StockService stockService;

	private static void assertStockNotFound(Throwable thrown) {
		assertThat(thrown)
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("productId=" + FIRST_PRODUCT_ID);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조회하면 실패한다.")
	void rejectGetStockWhenStockDoesNotExist() {

		// given
		given(stockRepository.findByProductId(FIRST_PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> stockService.getStock(FIRST_PRODUCT_ID));

		// then
		assertStockNotFound(thrown);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조정하면 실패한다.")
	void rejectAdjustStockWhenStockDoesNotExist() {

		// given
		given(stockRepository.findByProductId(FIRST_PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> stockService.adjustStock(FIRST_PRODUCT_ID, new AdjustStockRequest(10)));

		// then
		assertStockNotFound(thrown);
	}

	@Test
	@DisplayName("재고가 없는 상품을 차감하면 실패한다.")
	void rejectDecreaseStocksWhenStockDoesNotExist() {

		// given
		given(stockRepository.findByProductId(FIRST_PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(
			() -> stockService.decreaseStocks(List.of(new StockQuantity(FIRST_PRODUCT_ID, 3))));

		// then
		assertStockNotFound(thrown);
	}

	@Test
	@DisplayName("[CO-02] 상품 ID 오름차순으로 차감한다.")
	void decreaseStocksInProductIdOrderWhenItemsAreUnordered() {

		// given
		given(stockRepository.findByProductId(FIRST_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(FIRST_PRODUCT_ID, 10)));
		given(stockRepository.findByProductId(SECOND_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(SECOND_PRODUCT_ID, 10)));
		given(stockRepository.findByProductId(THIRD_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(THIRD_PRODUCT_ID, 10)));

		List<StockQuantity> items = List.of(
			new StockQuantity(THIRD_PRODUCT_ID, 3),
			new StockQuantity(FIRST_PRODUCT_ID, 3),
			new StockQuantity(SECOND_PRODUCT_ID, 3)
		);

		// when
		stockService.decreaseStocks(items);

		// then
		InOrder inOrder = inOrder(stockRepository);
		then(stockRepository).should(inOrder).findByProductId(FIRST_PRODUCT_ID);
		then(stockRepository).should(inOrder).findByProductId(SECOND_PRODUCT_ID);
		then(stockRepository).should(inOrder).findByProductId(THIRD_PRODUCT_ID);
	}

	@Test
	@DisplayName("[CO-02] 상품 ID 오름차순으로 복원한다.")
	void restoreStocksInProductIdOrderWhenItemsAreUnordered() {

		// given
		given(stockRepository.findByProductId(FIRST_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(FIRST_PRODUCT_ID, 10)));
		given(stockRepository.findByProductId(SECOND_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(SECOND_PRODUCT_ID, 10)));
		given(stockRepository.findByProductId(THIRD_PRODUCT_ID))
			.willReturn(Optional.of(Stock.create(THIRD_PRODUCT_ID, 10)));

		List<StockQuantity> items = List.of(
			new StockQuantity(THIRD_PRODUCT_ID, 3),
			new StockQuantity(FIRST_PRODUCT_ID, 3),
			new StockQuantity(SECOND_PRODUCT_ID, 3)
		);

		// when
		stockService.restoreStocks(items);

		// then
		InOrder inOrder = inOrder(stockRepository);
		then(stockRepository).should(inOrder).findByProductId(FIRST_PRODUCT_ID);
		then(stockRepository).should(inOrder).findByProductId(SECOND_PRODUCT_ID);
		then(stockRepository).should(inOrder).findByProductId(THIRD_PRODUCT_ID);
	}
}
