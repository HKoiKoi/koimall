package dev.hkoikoi.koimall.domain.stock.service;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

class StockConcurrencyTests extends IntegrationTestSupport {

	private static final Long PRODUCT_ID = 1L;
	private static final int REQUEST_COUNT = 100;
	private static final int THREAD_COUNT = 32;

	@Autowired
	private StockService stockService;

	@Autowired
	private StockRepository stockRepository;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@Disabled("2단계에서 락을 적용하기 전까지는 실패하는 테스트")
	@DisplayName("[ST-05] 동시에 차감해도 요청한 만큼 줄어든다.")
	void decreaseStockExactlyWhenRequestsAreConcurrent() throws InterruptedException {

		// given
		stockService.createStock(PRODUCT_ID, REQUEST_COUNT);
		List<StockQuantity> items = List.of(new StockQuantity(PRODUCT_ID, 1));

		CountDownLatch start = new CountDownLatch(1);
		CountDownLatch done = new CountDownLatch(REQUEST_COUNT);

		// when
		try (ExecutorService executorService = Executors.newFixedThreadPool(THREAD_COUNT)) {

			for (int i = 0; i < REQUEST_COUNT; i++) {
				executorService.submit(() -> {
					try {
						start.await();
						stockService.decreaseStocks(items);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
					} finally {
						done.countDown();
					}
				});
			}

			start.countDown();
			done.await();
		}

		// then
		int quantity = stockRepository.findByProductId(PRODUCT_ID).orElseThrow().getQuantity();
		assertThat(quantity).isZero();
	}
}
