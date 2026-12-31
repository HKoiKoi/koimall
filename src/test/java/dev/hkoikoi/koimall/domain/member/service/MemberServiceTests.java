package dev.hkoikoi.koimall.domain.member.service;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.dto.MemberResponse;
import dev.hkoikoi.koimall.domain.member.dto.UpdateMemberRequest;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.entity.MemberRole;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;

@ExtendWith(MockitoExtension.class)
class MemberServiceTests {

	private static final CreateMemberRequest REQUEST =
		new CreateMemberRequest("email@example.com", "password1", "name");

	@InjectMocks
	private MemberService memberService;

	@Mock
	private MemberRepository memberRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Test
	@DisplayName("[MB-02] 가입하면 비밀번호를 해시로 저장한다.")
	void createMemberWithEncodedPassword() {

		// given
		given(memberRepository.existsByEmail("email@example.com")).willReturn(false);
		given(passwordEncoder.encode("password1")).willReturn("encodedPassword");

		ArgumentCaptor<Member> captor = ArgumentCaptor.forClass(Member.class);

		// when
		memberService.createMember(REQUEST);

		// then
		then(memberRepository).should().saveAndFlush(captor.capture());
		assertThat(captor.getValue().getPassword()).isEqualTo("encodedPassword");
	}

	@Test
	@DisplayName("[MB-04] 가입하면 역할이 USER다.")
	void createMemberWithUserRole() {

		// given
		given(memberRepository.existsByEmail("email@example.com")).willReturn(false);
		given(passwordEncoder.encode("password1")).willReturn("encodedPassword");

		// when
		MemberResponse memberResponse = memberService.createMember(REQUEST);

		// then
		assertThat(memberResponse.role()).isEqualTo(MemberRole.USER);
	}

	@Test
	@DisplayName("[MB-01] 이미 가입된 이메일이면 가입을 거부한다.")
	void rejectMemberWhenEmailExists() {

		// given
		given(memberRepository.existsByEmail("email@example.com")).willReturn(true);

		// when
		Throwable thrown = catchThrowable(() -> memberService.createMember(REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.MEMBER_001);
		then(memberRepository).should(never()).saveAndFlush(any());
	}

	@Test
	@DisplayName("[MB-01] 저장할 때 유니크 제약을 위반하면 가입을 거부한다.")
	void rejectMemberWhenUniqueConstraintIsViolated() {

		// given
		given(memberRepository.existsByEmail("email@example.com")).willReturn(false);
		given(passwordEncoder.encode("password1")).willReturn("encodedPassword");
		given(memberRepository.saveAndFlush(any(Member.class)))
			.willThrow(new DataIntegrityViolationException("uk_members_email"));

		// when
		Throwable thrown = catchThrowable(() -> memberService.createMember(REQUEST));

		// then
		assertBusinessException(thrown, ErrorCode.MEMBER_001);
	}

	@Test
	@DisplayName("내 정보를 조회하면 회원 정보를 반환한다.")
	void getMemberWhenMemberExists() {

		// given
		Member member = Member.create("email@example.com", "encodedPassword", "name");
		ReflectionTestUtils.setField(member, "id", 1L);
		given(memberRepository.findById(1L)).willReturn(Optional.of(member));

		// when
		MemberResponse response = memberService.getMember(1L);

		// then
		assertThat(response.memberId()).isEqualTo(1L);
		assertThat(response.email()).isEqualTo("email@example.com");
		assertThat(response.name()).isEqualTo("name");
		assertThat(response.role()).isEqualTo(MemberRole.USER);
	}

	@Test
	@DisplayName("토큰의 회원이 없으면 조회를 거부한다.")
	void rejectRetrievalWhenMemberDoesNotExist() {

		// given
		given(memberRepository.findById(1L)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> memberService.getMember(1L));

		// then
		assertBusinessException(thrown, ErrorCode.AUTH_001);
	}

	@Test
	@DisplayName("내 이름을 수정한다.")
	void updateMemberWhenMemberExists() {

		// given
		Member member = Member.create("email@example.com", "encodedPassword", "name");
		given(memberRepository.findById(1L)).willReturn(Optional.of(member));

		// when
		MemberResponse response = memberService.updateMember(1L, new UpdateMemberRequest("newName"));

		// then
		assertThat(response.name()).isEqualTo("newName");
		assertThat(member.getName()).isEqualTo("newName");
	}

	@Test
	@DisplayName("토큰의 회원이 없으면 수정을 거부한다.")
	void rejectUpdateWhenMemberDoesNotExist() {

		// given
		given(memberRepository.findById(1L)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> memberService.updateMember(1L, new UpdateMemberRequest("newName")));

		// then
		assertBusinessException(thrown, ErrorCode.AUTH_001);
	}
}