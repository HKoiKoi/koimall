package dev.hkoikoi.koimall.domain.member.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.dto.MemberResponse;
import dev.hkoikoi.koimall.domain.member.dto.UpdateMemberRequest;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 커밋 결과를 확인하기 위해 @Transactional 붙이지 않음.
class MemberServiceIntegrationTests extends IntegrationTestSupport {

	private static final CreateMemberRequest REQUEST =
		new CreateMemberRequest("email@example.com", "password1", "name");

	@Autowired
	private MemberService memberService;

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("[MB-02] 가입한 회원의 비밀번호는 원문이 아닌 BCrypt 해시로 저장된다.")
	void createMemberWhenRequestIsValid() {

		// when
		MemberResponse response = memberService.createMember(REQUEST);

		// then
		Member member = memberRepository.findById(response.memberId()).orElseThrow();
		assertThat(member.getPassword()).isNotEqualTo(REQUEST.password());
		assertThat(passwordEncoder.matches(REQUEST.password(), member.getPassword())).isTrue();
	}

	@Test
	@DisplayName("[MB-01] 대소문자만 다른 이메일이면 가입을 거부한다.")
	void rejectMemberWhenEmailDiffersOnlyInCase() {

		// given
		memberService.createMember(REQUEST);
		CreateMemberRequest request = new CreateMemberRequest("EMAIL@EXAMPLE.COM", "password2", "name2");

		// when
		Throwable thrown = catchThrowable(() -> memberService.createMember(request));

		// then
		assertBusinessException(thrown, ErrorCode.MEMBER_001);

		assertThat(memberRepository.count()).isEqualTo(1);
	}

	@Test
	@DisplayName("수정한 이름은 DB에 저장된다.")
	void saveNameWhenMemberIsUpdated() {

		// given
		Long memberId = memberService.createMember(REQUEST).memberId();

		// when
		memberService.updateMember(memberId, new UpdateMemberRequest("newName"));

		// then
		Member member = memberRepository.findById(memberId).orElseThrow();
		assertThat(member.getName()).isEqualTo("newName");
	}
}
