package dev.hkoikoi.koimall.domain.order.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderItemRequest;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderRequest;
import dev.hkoikoi.koimall.domain.order.dto.OrderResponse;
import dev.hkoikoi.koimall.domain.order.repository.OrderRepository;
import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

// 롤백 여부와 커밋 결과를 확인하기 위해 @Transactional 붙이지 않음.
class OrderServiceIntegrationTests extends IntegrationTestSupport {

	@Autowired
	private OrderService orderService;

	@Autowired
	private ProductService productService;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("주문과 주문 상품을 저장하고 재고를 줄인다.")
	void saveOrderAndDecreaseStocks() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());

		ProductResponse piano = createProduct(furniture.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			ProductFixture.PIANO_PRICE,
			10
		);

		ProductResponse table = createProduct(
			furniture.getId(),
			ProductFixture.TABLE_NAME,
			ProductFixture.TABLE_DESCRIPTION,
			ProductFixture.TABLE_PRICE,
			20
		);

		// when
		OrderResponse response = orderService.createOrder(1L, new CreateOrderRequest(List.of(
			new CreateOrderItemRequest(piano.productId(), 2),
			new CreateOrderItemRequest(table.productId(), 3)
		)));

		// then
		assertThat(orderRepository.count()).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_items", Integer.class)).isEqualTo(2);
		assertThat(response.totalPrice()).isEqualTo(ProductFixture.PIANO_PRICE * 2 + ProductFixture.TABLE_PRICE * 3);
		assertThat(stockRepository.findByProductId(piano.productId()).orElseThrow().getQuantity()).isEqualTo(8);
		assertThat(stockRepository.findByProductId(table.productId()).orElseThrow().getQuantity()).isEqualTo(17);
	}

	@Test
	@DisplayName("[OD-08] 재고가 부족하면 모든 변경을 되돌린다.")
	void rollbackWhenStockIsNotEnough() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());

		ProductResponse piano = createProduct(furniture.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			ProductFixture.PIANO_PRICE,
			10
		);

		ProductResponse table = createProduct(
			furniture.getId(),
			ProductFixture.TABLE_NAME,
			ProductFixture.TABLE_DESCRIPTION,
			ProductFixture.TABLE_PRICE,
			20
		);

		// when
		Throwable thrown = catchThrowable(() -> orderService.createOrder(1L, new CreateOrderRequest(List.of(
			new CreateOrderItemRequest(piano.productId(), 2),
			new CreateOrderItemRequest(table.productId(), 23)
		))));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_001);

		assertThat(orderRepository.count()).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_items", Integer.class)).isZero();
		assertThat(stockRepository.findByProductId(piano.productId()).orElseThrow().getQuantity()).isEqualTo(10);
		assertThat(stockRepository.findByProductId(table.productId()).orElseThrow().getQuantity()).isEqualTo(20);
	}

	private ProductResponse createProduct(Long categoryId, String name, String description, Long price, int quantity) {
		return productService.createProduct(new CreateProductRequest(categoryId, name, description, price, quantity));
	}
}
