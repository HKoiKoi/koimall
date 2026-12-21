package dev.hkoikoi.koimall.domain.stock.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;

@ExtendWith(MockitoExtension.class)
class StockServiceTests {

	private static final Long PRODUCT_ID = 1L;

	@Mock
	private StockRepository stockRepository;

	@InjectMocks
	private StockService stockService;

	private static void assertStockNotFound(Throwable thrown) {
		assertThat(thrown)
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("productId=" + PRODUCT_ID);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조회하면 실패한다.")
	void rejectGetStockWhenStockDoesNotExist() {

		// given
		given(stockRepository.findByProductId(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> stockService.getStock(PRODUCT_ID));

		// then
		assertStockNotFound(thrown);
	}

	@Test
	@DisplayName("재고가 없는 상품을 조정하면 실패한다.")
	void rejectAdjustStockWhenStockDoesNotExist() {

		// given
		given(stockRepository.findByProductId(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> stockService.adjustStock(PRODUCT_ID, new AdjustStockRequest(10)));

		// then
		assertStockNotFound(thrown);
	}
}
