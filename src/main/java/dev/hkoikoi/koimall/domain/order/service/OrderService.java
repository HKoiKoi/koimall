package dev.hkoikoi.koimall.domain.order.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderItemRequest;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderRequest;
import dev.hkoikoi.koimall.domain.order.dto.OrderResponse;
import dev.hkoikoi.koimall.domain.order.entity.Order;
import dev.hkoikoi.koimall.domain.order.repository.OrderRepository;
import dev.hkoikoi.koimall.domain.product.dto.ProductSnapshotResponse;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.service.StockService;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OrderService {

	private final StockService stockService;

	private final ProductService productService;

	private final OrderRepository orderRepository;

	@Transactional
	public OrderResponse createOrder(Long memberId, CreateOrderRequest request) {

		validateItems(request.items());

		List<CreateOrderItemRequest> items = request.items().stream()
			.sorted(Comparator.comparing(CreateOrderItemRequest::productId))
			.toList();

		Map<Long, ProductSnapshotResponse> products = findOrderableProducts(items);

		Order order = Order.create(memberId);

		for (CreateOrderItemRequest item : items) {
			ProductSnapshotResponse product = products.get(item.productId());
			order.addItem(product.productId(), product.name(), product.price(), item.quantity());
		}

		List<StockQuantity> stockQuantity = items.stream()
			.map(item -> new StockQuantity(item.productId(), item.quantity()))
			.toList();

		stockService.decreaseStocks(stockQuantity);

		orderRepository.save(order);

		return OrderResponse.from(order);
	}

	private Map<Long, ProductSnapshotResponse> findOrderableProducts(List<CreateOrderItemRequest> items) {

		List<Long> productIds = items.stream()
			.map(CreateOrderItemRequest::productId)
			.toList();

		Map<Long, ProductSnapshotResponse> products = productService.getProductSnapshots(productIds).stream()
			.collect(Collectors.toMap(ProductSnapshotResponse::productId, Function.identity()));

		for (Long productId : productIds) {
			if (!products.containsKey(productId)) {
				throw new BusinessException(ErrorCode.PRODUCT_001, "상품 %d을(를) 찾을 수 없습니다.".formatted(productId));
			}
		}

		for (Long productId : productIds) {
			if (!products.get(productId).onSale()) {
				throw new BusinessException(ErrorCode.PRODUCT_004, "상품 %d은(는) 판매 중지되었습니다.".formatted(productId));
			}
		}

		return products;
	}

	private void validateItems(List<CreateOrderItemRequest> items) {

		if (items == null || items.isEmpty()) {
			throw new BusinessException(ErrorCode.ORDER_003);
		}

		long distinctProductCount = items.stream()
			.map(CreateOrderItemRequest::productId)
			.distinct()
			.count();

		if (distinctProductCount != items.size()) {
			throw new BusinessException(ErrorCode.ORDER_003);
		}
	}
}
