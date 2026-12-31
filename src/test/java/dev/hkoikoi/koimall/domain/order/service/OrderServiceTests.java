package dev.hkoikoi.koimall.domain.order.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderItemRequest;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderRequest;
import dev.hkoikoi.koimall.domain.order.dto.OrderItemResponse;
import dev.hkoikoi.koimall.domain.order.dto.OrderResponse;
import dev.hkoikoi.koimall.domain.order.entity.Order;
import dev.hkoikoi.koimall.domain.order.entity.OrderStatus;
import dev.hkoikoi.koimall.domain.order.repository.OrderRepository;
import dev.hkoikoi.koimall.domain.product.dto.ProductSnapshotResponse;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import dev.hkoikoi.koimall.domain.stock.dto.StockQuantity;
import dev.hkoikoi.koimall.domain.stock.service.StockService;

@ExtendWith(MockitoExtension.class)
class OrderServiceTests {

	private static final CreateOrderRequest REQUEST =
		new CreateOrderRequest(List.of(new CreateOrderItemRequest(1L, 2)));

	private static final CreateOrderRequest REVERSED_REQUEST =
		new CreateOrderRequest(List.of(
			new CreateOrderItemRequest(2L, 1),
			new CreateOrderItemRequest(1L, 2))
		);

	private static final ProductSnapshotResponse FIRST_PRODUCT =
		new ProductSnapshotResponse(1L, "쇼핑몰 모모프렌즈 풀장", 5_000_000L, true);

	private static final ProductSnapshotResponse SECOND_PRODUCT =
		new ProductSnapshotResponse(2L, "쇼핑몰 모던 키오스크", 1_500_000L, true);

	@InjectMocks
	private OrderService orderService;

	@Mock
	private StockService stockService;

	@Mock
	private ProductService productService;

	@Mock
	private OrderRepository orderRepository;

	@Test
	@DisplayName("[OD-09] 주문하면 상태가 ORDERED다.")
	void createOrderWithOrderedStatus() {

		// given
		given(productService.getProductSnapshots(List.of(1L))).willReturn(List.of(FIRST_PRODUCT));

		// when
		OrderResponse response = orderService.createOrder(1L, REQUEST);

		// then
		assertThat(response.status()).isEqualTo(OrderStatus.ORDERED);
		then(orderRepository).should().save(any(Order.class));
	}

	@Test
	@DisplayName("[OD-05] 주문 시점의 상품명과 가격을 담는다.")
	void createOrderWithProductSnapshot() {

		// given
		given(productService.getProductSnapshots(List.of(1L))).willReturn(List.of(FIRST_PRODUCT));

		// when
		OrderResponse response = orderService.createOrder(1L, REQUEST);

		// then
		assertThat(response.items())
			.containsExactly(new OrderItemResponse(1L, "쇼핑몰 모모프렌즈 풀장", 5_000_000L, 2));
	}

	@Test
	@DisplayName("[OD-06] 총 금액은 가격과 수량을 곱한 값의 합이다.")
	void createOrderWithCalculatedTotalPrice() {

		// given
		given(productService.getProductSnapshots(List.of(1L, 2L))).willReturn(List.of(FIRST_PRODUCT, SECOND_PRODUCT));

		// when
		OrderResponse response = orderService.createOrder(1L, REVERSED_REQUEST);

		// then
		assertThat(response.totalPrice()).isEqualTo(5_000_000L * 2 + 1_500_000L);
	}

	@Test
	@DisplayName("[CO-02] 상품 ID 오름차순으로 재고를 차감한다.")
	void decreaseStocksInProductIdOrder() {

		// given
		given(productService.getProductSnapshots(List.of(1L, 2L))).willReturn(List.of(FIRST_PRODUCT, SECOND_PRODUCT));

		// when
		orderService.createOrder(1L, REVERSED_REQUEST);

		// then
		then(stockService).should().decreaseStocks(List.of(
			new StockQuantity(1L, 2),
			new StockQuantity(2L, 1)
		));
	}

	@DisplayName("[OD-02] 주문 상품이 없으면 거부한다.")
	@ParameterizedTest
	@NullAndEmptySource
	void rejectOrderWhenItemsAreEmpty(List<CreateOrderItemRequest> items) {

		// given
		CreateOrderRequest request = new CreateOrderRequest(items);

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, request));

		// then
		assertBusinessException(thrown, ErrorCode.ORDER_003);

		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("[OD-03] 같은 상품이 두 번 있으면 거부한다.")
	void rejectOrderWhenProductIsDuplicated() {

		// given
		CreateOrderRequest request = new CreateOrderRequest(List.of(
			new CreateOrderItemRequest(1L, 2),
			new CreateOrderItemRequest(1L, 1)
		));

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, request));

		// then
		assertBusinessException(thrown, ErrorCode.ORDER_003);

		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("[OD-04] 없는 상품이 있으면 거부한다.")
	void rejectOrderWhenProductDoesNotExist() {

		// given
		given(productService.getProductSnapshots(List.of(1L))).willReturn(List.of());

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.PRODUCT_001);

		then(stockService).should(never()).decreaseStocks(any());
		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("[OD-04] 판매 중지 상품이 있으면 거부한다.")
	void rejectOrderWhenProductIsStopped() {

		// given
		ProductSnapshotResponse stoppedProduct = new ProductSnapshotResponse(1L, "선샤인 라탄 매트", 50_000L, false);
		given(productService.getProductSnapshots(List.of(1L))).willReturn(List.of(stoppedProduct));

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.PRODUCT_004);

		then(stockService).should(never()).decreaseStocks(any());
		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("없는 상품을 판매 중지 상품보다 먼저 알린다.")
	void rejectMissingProductBeforeStoppedProduct() {

		// given
		ProductSnapshotResponse stoppedProduct = new ProductSnapshotResponse(1L, "선샤인 라탄 매트", 50_000L, false);
		given(productService.getProductSnapshots(List.of(1L, 2L))).willReturn(List.of(stoppedProduct));

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, REVERSED_REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.PRODUCT_001);
	}

	@Test
	@DisplayName("[OD-07] 재고가 부족하면 주문을 저장하지 않는다.")
	void rejectOrderWhenStockIsNotEnough() {

		// given
		given(productService.getProductSnapshots(List.of(1L))).willReturn(List.of(FIRST_PRODUCT));
		willThrow(new BusinessException(ErrorCode.STOCK_001))
			.given(stockService).decreaseStocks(List.of(new StockQuantity(1L, 2)));

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_001);

		then(orderRepository).should(never()).save(any());
	}
}
