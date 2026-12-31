package dev.hkoikoi.koimall.domain.member.controller;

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
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 406을 응답하는 요청이 데이터를 바꾸지 않는지 확인한다.
// 서비스가 커밋한 결과를 확인해야 하므로 @Transactional을 붙이지 않는다.
class MemberNotAcceptableControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/members";

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 회원을 가입시키지 않는다.")
	void rejectMemberCreationWhenAcceptIsUnsupported() {

		// given
		String request = """
			{"email": "hina@gehenna.com", "password": "Hina0219!@#", "name": "히나"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(memberRepository.count()).isZero();
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식이면 이름을 바꾸지 않는다.")
	void rejectMemberUpdateWhenAcceptIsUnsupported() {

		// given
		Member member = memberRepository.save(Member.create("hina@gehenna.com", "encodedPassword", "히나"));
		String token = jwtTokenProvider.issue(member.getId(), "USER").value();
		String request = """
			{"name": "히나2"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL + "/me")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
			.accept(MediaType.TEXT_XML)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_007);
		assertThat(memberRepository.findById(member.getId()).orElseThrow().getName()).isEqualTo("히나");
	}
}
