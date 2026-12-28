package dev.hkoikoi.koimall.domain.member.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.dto.LoginRequest;
import dev.hkoikoi.koimall.domain.member.dto.LoginResponse;
import dev.hkoikoi.koimall.domain.member.dto.MemberResponse;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 커밋 결과를 확인하기 위해 @Transactional 붙이지 않음.
class AuthServiceIntegrationTests extends IntegrationTestSupport {

	private static final CreateMemberRequest MEMBER_REQUEST =
		new CreateMemberRequest("hina@gehenna.com", "Hina0219!@#", "히나");

	@Autowired
	private AuthService authService;

	@Autowired
	private MemberService memberService;

	@Autowired
	private SecretKey secretKey;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("[MB-01] 이메일의 대소문자가 달라도 로그인한다.")
	void returnTokenWhenEmailCaseIsDifferent() {

		// given
		MemberResponse member = memberService.createMember(MEMBER_REQUEST);
		LoginRequest request = new LoginRequest("Hina@Gehenna.COM", "Hina0219!@#");

		// when
		LoginResponse response = authService.login(request);

		// then
		Jwt jwt = NimbusJwtDecoder.withSecretKey(secretKey).build().decode(response.accessToken());
		assertThat(jwt.getSubject()).isEqualTo(String.valueOf(member.memberId()));
	}

	@Test
	@DisplayName("[MB-05] 72바이트를 넘는 비밀번호는 로그인을 거부한다.")
	void rejectLoginWhenPasswordExceeds72Bytes() {

		// given
		memberService.createMember(MEMBER_REQUEST);
		LoginRequest request = new LoginRequest("hina@gehenna.com", "a".repeat(73));

		// when
		Throwable thrown = catchThrowable(() -> authService.login(request));

		// then
		assertBusinessException(thrown, ErrorCode.AUTH_003);
	}
}
