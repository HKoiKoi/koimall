package dev.hkoikoi.koimall.domain.order.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;
import dev.hkoikoi.koimall.domain.order.entity.OrderStatus;
import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class OrderControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/orders";

	@Autowired
	private ProductService productService;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@Test
	@DisplayName("주문하면 201과 주문 정보를 응답한다.")
	void createOrderWhenRequestIsValid() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());

		ProductResponse piano = productService.createProduct(new CreateProductRequest(
			furniture.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			ProductFixture.PIANO_PRICE,
			10
		));

		String request = """
			{"items": [{"productId": %d, "quantity": 2}]}
			""".formatted(piano.productId());

		// when
		MvcTestResult result = createOrder(userAuthorization(), request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.hasPathSatisfying("$.data.status",
				status -> assertThat(status).isEqualTo(OrderStatus.ORDERED.name()))
			.hasPathSatisfying("$.data.totalPrice",
				totalPrice -> assertThat(totalPrice).asNumber().isEqualTo(ProductFixture.PIANO_PRICE.intValue() * 2))
			.hasPathSatisfying("$.data.items[0].productId",
				productId -> assertThat(productId).asNumber().isEqualTo(piano.productId().intValue()))
			.hasPathSatisfying("$.data.items[0].productName",
				productName -> assertThat(productName).isEqualTo(ProductFixture.PIANO_NAME))
			.hasPathSatisfying("$.data.items[0].orderPrice",
				orderPrice -> assertThat(orderPrice).asNumber().isEqualTo(ProductFixture.PIANO_PRICE.intValue()))
			.hasPathSatisfying("$.data.items[0].quantity",
				quantity -> assertThat(quantity).isEqualTo(2));
	}

	@Test
	@DisplayName("[OD-01] 관리자가 주문하면 403을 응답한다.")
	void rejectOrderWhenMemberIsAdmin() {

		// given
		String request = """
			{"items": [{"productId": 1, "quantity": 1}]}
			""";

		// when
		MvcTestResult result = createOrder(adminAuthorization(), request);

		// then
		assertProblemDetail(result, ErrorCode.AUTH_002);
	}

	@Test
	@DisplayName("토큰 없이 주문하면 401을 응답한다.")
	void rejectOrderWhenTokenIsMissing() {

		// given
		String request = """
			{"items": [{"productId": 1, "quantity": 1}]}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@Test
	@DisplayName("[OD-03] 수량이 1보다 작으면 거부한다.")
	void rejectOrderWhenQuantityIsLessThanOne() {

		// given
		String request = """
			{"items": [{"productId": 1, "quantity": 0}]}
			""";

		// when
		MvcTestResult result = createOrder(userAuthorization(), request);

		// then
		assertFieldError(result, "items[0].quantity");
	}

	@Test
	@DisplayName("주문 상품에 null이 있으면 거부한다.")
	void rejectOrderWhenItemIsNull() {

		// given
		String request = """
			{"items": [null]}
			""";

		// when
		MvcTestResult result = createOrder(userAuthorization(), request);

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);
	}

	@Test
	@DisplayName("[OD-02] items가 없으면 거부한다.")
	void rejectOrderWhenItemsAreMissing() {

		// when
		MvcTestResult result = createOrder(userAuthorization(), "{}");

		// then
		assertProblemDetail(result, ErrorCode.ORDER_003);
	}

	private String userAuthorization() {
		return "Bearer " + jwtTokenProvider.issue(1L, "USER").value();
	}

	private MvcTestResult createOrder(String authorization, String request) {
		return mockMvcTester
			.post().uri(URL)
			.header(HttpHeaders.AUTHORIZATION, authorization)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();
	}
}
