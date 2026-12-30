package dev.hkoikoi.koimall.common.security;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.member.entity.MemberRole;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

@Transactional
class AuthorizationControllerTests extends IntegrationTestSupport {

	private static final String PRODUCT_URL = "/api/v1/products";
	private static final String CATEGORY_URL = "/api/v1/categories";

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;
	@Autowired
	private JwtEncoder jwtEncoder;

	static Stream<Arguments> adminApis() {
		return Stream.of(
			Arguments.of(HttpMethod.POST, CATEGORY_URL),
			Arguments.of(HttpMethod.PATCH, CATEGORY_URL + "/1"),
			Arguments.of(HttpMethod.POST, PRODUCT_URL),
			Arguments.of(HttpMethod.PATCH, PRODUCT_URL + "/1"),
			Arguments.of(HttpMethod.POST, PRODUCT_URL + "/1/stop"),
			Arguments.of(HttpMethod.PATCH, PRODUCT_URL + "/1/stock")
		);
	}

	@DisplayName("토큰 없이 관리자 API를 호출하면 AUTH-001로 응답한다.")
	@MethodSource("adminApis")
	@ParameterizedTest
	void rejectAdminApiWhenTokenIsMissing(HttpMethod method, String url) {

		// when
		MvcTestResult result = mockMvcTester
			.method(method).uri(url)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@DisplayName("[MB-04] USER 토큰으로 관리자 API를 호출하면 AUTH-002로 응답한다.")
	@MethodSource("adminApis")
	@ParameterizedTest
	void rejectAdminApiWhenRoleIsUser(HttpMethod method, String url) {

		// when
		MvcTestResult result = mockMvcTester
			.method(method).uri(url)
			.header(HttpHeaders.AUTHORIZATION, userAuthorization())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_002);
	}

	@Test
	@DisplayName("토큰이 없으면 카테고리를 등록하지 않는다.")
	void keepDataWhenTokenIsMissing() {

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(CATEGORY_URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{
					"name": "가구"
				}
				""")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);

		assertThat(categoryRepository.count()).isZero();
	}

	@Test
	@DisplayName("USER 토큰이면 재고를 조정하지 않는다.")
	void keepDataWhenRoleIsUser() {

		// given
		Product product = saveProduct();
		stockRepository.save(Stock.create(product.getId(), 10));

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(PRODUCT_URL + "/{productId}/stock", product.getId())
			.header(HttpHeaders.AUTHORIZATION, userAuthorization())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{
					"delta": 5
				}
				""")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_002);

		assertThat(stockRepository.findByProductId(product.getId()).orElseThrow().getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("만료된 토큰은 AUTH-001로 응답한다.")
	void rejectExpiredToken() {

		// given
		Instant now = Instant.now();
		String token = encode(jwtEncoder, now.minus(Duration.ofHours(1)), now.minus(Duration.ofMinutes(10)));

		// when
		MvcTestResult result = postCategory(token);

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@Test
	@DisplayName("서명이 틀린 토큰은 AUTH-001로 응답한다.")
	void rejectTokenSignedWithAnotherKey() {

		// given
		JwtEncoder anotherJwtEncode =
			NimbusJwtEncoder.withSecretKey(
				new SecretKeySpec(
					"another-secret-key-for-test-32bytes!".getBytes(StandardCharsets.UTF_8), "HmacSHA256")
			).build();
		Instant now = Instant.now();
		String token = encode(anotherJwtEncode, now, now.plus(Duration.ofMinutes(30)));

		// when
		MvcTestResult result = postCategory(token);

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@Test
	@DisplayName("누구나 호출할 수 있는 API도 잘못된 토큰을 보내면 AUTH-001로 응답한다.")
	void rejectInvalidTokenOnPublicApi() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(CATEGORY_URL)
			.header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@ValueSource(strings = {
		CATEGORY_URL,
		PRODUCT_URL,
		PRODUCT_URL + "/{productId}",
		PRODUCT_URL + "/{productId}/stock"
	})
	@DisplayName("조회 API는 토큰 없이 호출할 수 있다.")
	@ParameterizedTest
	void allowQueryWithoutToken(String url) {

		// given
		Product product = saveProduct();
		stockRepository.save(Stock.create(product.getId(), 10));

		// when
		MvcTestResult result = url.contains("{productId}")
			? mockMvcTester.get().uri(url, product.getId()).exchange()
			: mockMvcTester.get().uri(url).exchange();

		// then
		assertThat(result).hasStatus(HttpStatus.OK);
	}

	private String userAuthorization() {
		return "Bearer " + jwtTokenProvider.issue(1L, MemberRole.USER.name()).value();
	}

	private String encode(JwtEncoder jwtEncoder, Instant issuedAt, Instant expiresAt) {

		JwtClaimsSet claimsSet = JwtClaimsSet.builder()
			.subject("1")
			.claim("role", MemberRole.ADMIN.name())
			.issuedAt(issuedAt)
			.expiresAt(expiresAt)
			.build();

		JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();

		return jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claimsSet)).getTokenValue();
	}

	private MvcTestResult postCategory(String token) {
		return mockMvcTester
			.post().uri(CATEGORY_URL)
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{
					"name": "가구"
				}
				""")
			.exchange();
	}

	private Product saveProduct() {

		Category furniture = categoryRepository.save(CategoryFixture.furniture());

		return productRepository.save(ProductFixture.piano(furniture));
	}
}
