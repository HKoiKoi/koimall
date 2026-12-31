package dev.hkoikoi.koimall.domain.order.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;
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

// 406을 응답하는 요청이 데이터를 바꾸지 않는지 확인한다.
// 서비스가 커밋한 결과를 확인해야 하므로 @Transactional을 붙이지 않는다.
class OrderNotAcceptableControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/orders";

	@Autowired
	private ProductService productService;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private StockRepository stockRepository;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 주문하지 않는다.")
	void rejectOrderWhenAcceptIsUnsupported() {

		// given
		Category furniture = categoryRepository.save(CategoryFixture.furniture());
		ProductResponse piano = productService.createProduct(new CreateProductRequest(
			furniture.getId(),
			ProductFixture.PIANO_NAME,
			ProductFixture.PIANO_DESCRIPTION,
			ProductFixture.PIANO_PRICE,
			10
		));
		String token = jwtTokenProvider.issue(1L, "USER").value();
		String request = """
			{"items": [{"productId": %d, "quantity": 2}]}
			""".formatted(piano.productId());

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(orderRepository.count()).isZero();
		assertThat(stockRepository.findByProductId(piano.productId()).orElseThrow().getQuantity()).isEqualTo(10);
	}
}
