package dev.hkoikoi.koimall.domain.stock.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class StockService {

	private final StockRepository stockRepository;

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

	private Stock findStockByProductId(Long productId) {
		return stockRepository.findByProductId(productId)
			.orElseThrow(() -> new IllegalStateException("상품의 재고가 없습니다. productId=" + productId));
	}
}
