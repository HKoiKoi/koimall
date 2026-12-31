package dev.hkoikoi.koimall.domain.member.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

@Transactional
class MemberControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/members";

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	private static String createRequest(String email, String password, String name) {
		return """
			{
				"email": "%s",
				"password": "%s",
				"name": "%s"
			}
			""".formatted(email, password, name);
	}

	@Test
	@DisplayName("올바른 값으로 가입하면 회원을 만든다.")
	void createMemberWhenRequestIsValid() {

		// given
		String request =
			createRequest("hina@gehenna.com", "Hina0219!@#", "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.hasPath("$.data.memberId")
			.hasPath("$.data.createdAt")
			.hasPathSatisfying("$.data.email",
				email -> assertThat(email).isEqualTo("hina@gehenna.com"))
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("히나"))
			.hasPathSatisfying("$.data.role",
				role -> assertThat(role).isEqualTo("USER"));
	}

	@Test
	@DisplayName("[MB-02] 가입 응답에는 비밀번호가 없다.")
	void returnNoPasswordWhenMemberIsCreated() {

		// given
		String request = createRequest("hina@gehenna.com", "Hina0219!@#", "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertThat(result)
			.bodyJson()
			.doesNotHavePath("$.data.password");
	}

	@Test
	@DisplayName("[MB-04] 역할을 ADMIN으로 보내도 USER로 가입한다.")
	void createUserWhenRequestHasAdminRole() {

		// given
		String request = """
			{
				"email": "hina@gehenna.com",
				"password": "Hina0219!@#",
				"name": "히나",
				"role": "ADMIN"
			}
			""";

		// when
		MvcTestResult result = signUp(request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.hasPathSatisfying("$.data.role",
				role -> assertThat(role).isEqualTo("USER"));
	}

	@Test
	@DisplayName("이메일의 공백을 제거하고 소문자로 저장한다.")
	void createMemberWithNormalizedEmail() {

		// given
		String request = createRequest("  Hina@Gehenna.COM   ", "Hina0219!@#", "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.data.email",
				email -> assertThat(email).isEqualTo("hina@gehenna.com"));
	}

	@DisplayName("[MB-02] 비밀번호가 8자이거나 72자이면 가입한다.")
	@ValueSource(strings = {
		"12345678",
		"123456789012345678901234567890123456789012345678901234567890123456789012"
	})
	@ParameterizedTest
	void acceptPasswordWhenLengthIsBoundary(String password) {

		// given
		String request = createRequest("hina@gehenna.com", password, "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertThat(result).hasStatus(HttpStatus.CREATED);
	}

	@DisplayName("[MB-02] 비밀번호가 7자이거나 73자이면 거부한다.")
	@ValueSource(strings = {
		"1234567",
		"1234567890123456789012345678901234567890123456789012345678901234567890123"
	})
	@ParameterizedTest
	void rejectMemberWhenPasswordLengthIsInvalid(String password) {

		// given
		String request = createRequest("hina@gehenna.com", password, "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "password");
	}

	@DisplayName("[MB-02] 비밀번호에 공백이나 한글이 있으면 거부한다.")
	@ValueSource(strings = {
		"pass word1",
		"비밀번호1234"
	})
	@ParameterizedTest
	void rejectMemberWhenPasswordHasInvalidChar(String password) {

		// given
		String request = createRequest("hina@gehenna.com", password, "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "password");
	}

	@Test
	@DisplayName("[MB-02] 비밀번호가 없으면 거부한다.")
	void rejectMemberWhenPasswordIsMissing() {

		// given
		String request = """
			{
				"email": "hina@gehenna.com",
				"name": "히나"
			}
			""";

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "password");
	}

	@Test
	@DisplayName("[MB-01] 이메일 형식이 아니면 거부한다.")
	void rejectMemberWhenEmailIsInvalid() {

		// given
		String request = createRequest("hina", "Hina0219!@#", "히나");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "email");
	}

	@Test
	@DisplayName("[MB-03] 이름이 31자이면 거부한다.")
	void rejectMemberWhenNameIsTooLong() {

		// given
		String request = createRequest("hina@gehenna.com", "Hina0219!@#", "a".repeat(31));

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "name");
	}

	@Test
	@DisplayName("[MB-03] 이름이 공백뿐이면 거부한다.")
	void rejectMemberWhenNameIsBlank() {

		// given
		String request = createRequest("hina@gehenna.com", "Hina0219!@#", "   ");

		// when
		MvcTestResult result = signUp(request);

		// then
		assertFieldError(result, "name");
	}

	@Test
	@DisplayName("[MB-01] 이미 가입된 이메일이면 409를 응답한다.")
	void rejectMemberWhenEmailExists() {

		// given
		String request = createRequest("hina@gehenna.com", "Hina0219!@#", "히나");

		signUp(request);

		// when
		MvcTestResult result = signUp(request);

		// then
		assertProblemDetail(result, ErrorCode.MEMBER_001);
	}

	@Test
	@DisplayName("토큰의 회원 정보를 응답한다.")
	void getMeWhenTokenIsValid() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = jwtTokenProvider.issue(member.getId(), "USER").value();

		// when
		MvcTestResult result = getMe(token);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.memberId",
				memberId -> assertThat(memberId).asNumber().isEqualTo(member.getId().intValue()))
			.hasPathSatisfying("$.data.email",
				email -> assertThat(email).isEqualTo("hina@gehenna.com"))
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("히나"))
			.hasPathSatisfying("$.data.role",
				role -> assertThat(role).isEqualTo("USER"));
	}

	@Test
	@DisplayName("[MB-02] 내 정보 응답에는 비밀번호가 없다.")
	void returnNoPasswordWhenMeIsRequested() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = jwtTokenProvider.issue(member.getId(), "USER").value();

		// when
		MvcTestResult result = getMe(token);

		// then
		assertThat(result)
			.bodyJson()
			.doesNotHavePath("$.data.password");
	}

	@Test
	@DisplayName("관리자도 내 정보를 조회한다.")
	void getMeWhenMemberIsAdmin() {

		// given
		Member member = memberRepository.save(Member.createAdmin("hina@gehenna.com", "encodedPassword", "히나"));
		String token = jwtTokenProvider.issue(member.getId(), "ADMIN").value();

		// when
		MvcTestResult result = getMe(token);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.memberId",
				memberId -> assertThat(memberId).asNumber().isEqualTo(member.getId().intValue()))
			.hasPathSatisfying("$.data.email",
				email -> assertThat(email).isEqualTo("hina@gehenna.com"))
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("히나"))
			.hasPathSatisfying("$.data.role",
				role -> assertThat(role).isEqualTo("ADMIN"));
	}

	@Test
	@DisplayName("토큰 없이 내 정보를 조회하면 401을 응답한다.")
	void rejectGetMeWhenTokenIsMissing() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL + "/me")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	@Test
	@DisplayName("토큰의 회원이 없으면 401을 응답한다.")
	void rejectGetMeWhenMemberDoesNotExist() {

		// given
		String token = jwtTokenProvider.issue(999L, "USER").value();

		// when
		MvcTestResult result = getMe(token);

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	private MvcTestResult signUp(String request) {
		return mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();
	}

	private MvcTestResult getMe(String token) {
		return mockMvcTester
			.get().uri(URL + "/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.exchange();
	}
}