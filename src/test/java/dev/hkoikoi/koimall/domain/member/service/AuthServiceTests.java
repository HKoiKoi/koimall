package dev.hkoikoi.koimall.domain.member.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.security.AccessToken;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;
import dev.hkoikoi.koimall.domain.member.dto.LoginRequest;
import dev.hkoikoi.koimall.domain.member.dto.LoginResponse;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

	private static final LoginRequest REQUEST = new LoginRequest("hina@gehenna.com", "Hina0219!@#");

	private final Member member = Member.create("hina@gehenna.com", "encodedPassword", "히나");

	@InjectMocks
	private AuthService authService;

	@Mock
	private MemberRepository memberRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtTokenProvider jwtTokenProvider;

	@Test
	@DisplayName("[ADR-0005] 이메일과 비밀번호가 맞으면 토큰을 반환한다.")
	void returnTokenWhenCredentialsMatch() {

		// given
		ReflectionTestUtils.setField(member, "id", 1L);

		given(memberRepository.findByEmail(REQUEST.email())).willReturn(Optional.of(member));
		given(passwordEncoder.matches("Hina0219!@#", "encodedPassword")).willReturn(true);
		given(jwtTokenProvider.issue(1L, "USER")).willReturn(new AccessToken("accessToken", 1800));

		// when
		LoginResponse response = authService.login(REQUEST);

		// then
		assertThat(response).isEqualTo(new LoginResponse("accessToken", "Bearer", 1800));
	}

	@Test
	@DisplayName("[MB-05] 없는 이메일이면 로그인을 거부한다.")
	void rejectLoginWhenEmailDoesNotExist() {

		// given
		given(memberRepository.findByEmail("hina@gehenna.com")).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> authService.login(REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.AUTH_003);
		then(jwtTokenProvider).should(never()).issue(anyLong(), anyString());
	}

	@Test
	@DisplayName("[MB-05] 비밀번호가 틀리면 로그인을 거부한다.")
	void rejectLoginWhenPasswordDoesNotMatch() {

		// given
		given(memberRepository.findByEmail("hina@gehenna.com")).willReturn(Optional.of(member));
		given(passwordEncoder.matches("Hina0219!@#", "encodedPassword")).willReturn(false);

		// when
		Throwable thrown = catchThrowable(() -> authService.login(REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.AUTH_003);
		then(jwtTokenProvider).should(never()).issue(anyLong(), anyString());
	}

	@Test
	@DisplayName("[MB-05] 없는 이메일이어도 비밀번호를 비교한다.")
	void compareDummyHashWhenEmailDoesNotExist() {

		// given
		given(memberRepository.findByEmail("hina@gehenna.com")).willReturn(Optional.empty());

		// when
		catchThrowable(() -> authService.login(REQUEST));

		// then
		then(passwordEncoder).should().matches(eq("Hina0219!@#"), any());
	}
}