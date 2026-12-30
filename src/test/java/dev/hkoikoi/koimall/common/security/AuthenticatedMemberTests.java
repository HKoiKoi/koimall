package dev.hkoikoi.koimall.common.security;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.hkoikoi.koimall.support.IntegrationTestSupport;

@Import(AuthenticatedMemberTests.TestController.class)
public class AuthenticatedMemberTests extends IntegrationTestSupport {

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@Test
	@DisplayName("토큰의 회원 ID와 역할을 Controller에 주입한다.")
	void injectAuthenticatedMember() {

		// given
		String token = jwtTokenProvider.issue(7L, "USER").value();

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.isLenientlyEqualTo("""
				{
					"memberId": 7,
					"role": "USER"
				}
				""");
	}

	@RestController
	static class TestController {

		@GetMapping("/test/me")
		AuthenticatedMember me(@AuthenticationPrincipal AuthenticatedMember member) {
			return member;
		}
	}
}

