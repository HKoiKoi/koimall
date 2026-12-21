package dev.hkoikoi.koimall.domain.stock.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class StockService {

	private final StockRepository stockRepository;

	private static List<StockQuantity> sortByProductId(List<StockQuantity> requests) {
		return requests.stream()
			.sorted(Comparator.comparing(StockQuantity::productId))
			.toList();
	}

	public StockResponse getStock(Long productId) {

		Stock stock = findStockByProductId(productId);

		return StockResponse.from(stock);
	}

	@Transactional
	public void createStock(Long productId, int quantity) {
		stockRepository.save(Stock.create(productId, quantity));
	}

	@Transactional
	public StockResponse adjustStock(Long productId, AdjustStockRequest request) {

		Stock stock = findStockByProductId(productId);

		stock.adjust(request.delta());

		return StockResponse.from(stock);
	}

	@Transactional
	public void decreaseStocks(List<StockQuantity> items) {

		List<StockQuantity> sortedItems = sortByProductId(items);

		for (StockQuantity request : sortedItems) {
			Stock stock = findStockByProductId(request.productId());
			stock.decrease(request.quantity());
		}
	}

	@Transactional
	public void restoreStocks(List<StockQuantity> items) {

		List<StockQuantity> sortedItems = sortByProductId(items);

		for (StockQuantity request : sortedItems) {
			Stock stock = findStockByProductId(request.productId());
			stock.restore(request.quantity());
		}
	}

	private Stock findStockByProductId(Long productId) {
		return stockRepository.findByProductId(productId)
			.orElseThrow(() -> new IllegalStateException("상품의 재고가 없습니다. productId=" + productId));
	}
}
