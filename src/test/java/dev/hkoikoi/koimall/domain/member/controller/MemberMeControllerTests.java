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
class MemberMeControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/members/me";

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@Test
	@DisplayName("토큰의 회원 정보를 응답한다.")
	void getMeWhenTokenIsValid() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = issueToken(member);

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
		String token = issueToken(member);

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
		String token = issueToken(member);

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
			.get().uri(URL)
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

	@Test
	@DisplayName("이름을 수정하면 이후 조회에 반영된다.")
	void updateMeWhenRequestIsValid() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = issueToken(member);
		String request = """
			{
				"name": "히나2"
			}
			""";

		// when
		MvcTestResult result = updateMe(token, request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("히나2"));

		Member foundMember = memberRepository.findById(member.getId()).orElseThrow();
		assertThat(foundMember.getName()).isEqualTo("히나2");
	}

	@Test
	@DisplayName("[MB-03] 앞뒤 공백을 뺀 이름이 30자이면 수정된다.")
	void acceptUpdateWhenNameLengthIsBoundary() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = issueToken(member);
		String request = """
			{
				"name": "           %s   "
			}
			""".formatted("a".repeat(30));

		// when
		MvcTestResult result = updateMe(token, request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("a".repeat(30)));
	}

	@DisplayName("[MB-03] 이름이 공백뿐이거나 31자이면 거부한다.")
	@ValueSource(strings = {
		"",
		"   ",
		"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
	})
	@ParameterizedTest
	void rejectUpdateWhenNameIsInvalid(String name) {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = issueToken(member);
		String request = """
			{
				"name": "%s"
			}
			""".formatted(name);

		// when
		MvcTestResult result = updateMe(token, request);

		// then
		assertFieldError(result, "name");

		assertThat(memberRepository.findById(member.getId()).orElseThrow().getName()).isEqualTo("히나");
	}

	@Test
	@DisplayName("[MB-04] 역할을 ADMIN으로 보내도 바뀌지 않는다.")
	void keepRoleWhenRequestHasAdminRole() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = issueToken(member);
		String request = """
			{
				"name": "히나2",
				"role": "ADMIN"
			}
			""";

		// when
		MvcTestResult result = updateMe(token, request);

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.bodyJson()
			.hasPathSatisfying("$.data.role",
				role -> assertThat(role).isEqualTo("USER"));
	}

	@Test
	@DisplayName("토큰 없이 이름을 수정하면 401을 응답한다.")
	void rejectUpdateMeWhenTokenIsMissing() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String request = """
			{
				"name": "히나2"
			}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.AUTH_001);
	}

	private MvcTestResult getMe(String token) {
		return mockMvcTester
			.get().uri(URL)
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.exchange();
	}

	private MvcTestResult updateMe(String token, String request) {
		return mockMvcTester
			.patch().uri(URL)
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();
	}

	private String issueToken(Member member) {
		return jwtTokenProvider.issue(member.getId(), member.getRole().name()).value();
	}
}