package dev.hkoikoi.koimall.domain.member.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

@Transactional
class AuthControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/auth";

	private static String createRequest(String email, String password, String name) {
		return """
			{
				"email": "%s",
				"password": "%s",
				"name": "%s"
			}
			""".formatted(email, password, name);
	}

	private static String loginRequest(String email, String password) {
		return """
			{
				"email": "%s",
				"password": "%s"
			}
			""".formatted(email, password);
	}

	@Test
	@DisplayName("로그인에 성공하면 200과 토큰을 응답한다.")
	void returnTokenWhenLoginSucceeds() {

		// given
		signUp(createRequest("hina@gehenna.com", "Hina0219!@#", "히나"));
		String request = loginRequest("hina@gehenna.com", "Hina0219!@#");

		// when
		MvcTestResult result = login(URL + "/login", request);

		// then
		assertThat(result)
			.hasStatus(200)
			.bodyJson()
			.hasPathSatisfying("$.data.accessToken",
				accessToken -> assertThat(accessToken).asString().isNotBlank())
			.hasPathSatisfying("$.data.tokenType",
				tokenType -> assertThat(tokenType).asString().isEqualTo("Bearer"))
			.hasPathSatisfying("$.data.expiresIn",
				expiresIn -> assertThat(expiresIn).isEqualTo(1800));
	}

	@DisplayName("이메일이 비어 있으면 거부한다.")
	@ValueSource(strings = {"", "  "})
	@ParameterizedTest
	void rejectRequestWhenEmailIsBlank(String email) {

		// given
		String request = loginRequest(email, "Hina0219!@#");

		// when
		MvcTestResult result = login(URL + "/login", request);

		// then
		assertFieldError(result, "email");
	}

	@DisplayName("비밀번호가 비어 있으면 거부한다.")
	@ValueSource(strings = {"", "  "})
	@ParameterizedTest
	void rejectRequestWhenPasswordIsBlank(String password) {

		// given
		String request = loginRequest("hina@gehenna.com", password);

		// when
		MvcTestResult result = login(URL + "/login", request);

		// then
		assertFieldError(result, "password");
	}

	@Test
	@DisplayName("[MB-05] 인증에 실패하면 401을 응답한다.")
	void rejectLoginWhenCredentialsDoNotMatch() {

		// given
		signUp(createRequest("hina@gehenna.com", "Hina0219!@#", "히나"));
		String request = loginRequest("hina@gehenna.com", "WrongPassword!@#");

		// when
		MvcTestResult result = login(URL + "/login", request);

		// then
		assertProblemDetail(result, ErrorCode.AUTH_003);
	}

	private MvcTestResult login(String URL, String request) {
		return mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();
	}

	private void signUp(String request) {
		login("/api/v1/members", request);
	}
}