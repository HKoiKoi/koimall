package dev.hkoikoi.koimall.domain.member.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.dto.MemberResponse;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MemberService {

	private final MemberRepository memberRepository;

	private final PasswordEncoder passwordEncoder;

	private static void rejectDuplicateEmail(boolean duplicated) {
		if (duplicated) {
			throw new BusinessException(ErrorCode.MEMBER_001);
		}
	}

	private static void writeWithUniqueEmail(Runnable write) {
		try {
			write.run();
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.MEMBER_001);
		}
	}

	public MemberResponse getMember(Long memberId) {

		Member member = memberRepository.findById(memberId)
			.orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));

		return MemberResponse.from(member);
	}

	@Transactional
	public MemberResponse createMember(CreateMemberRequest request) {

		rejectDuplicateEmail(memberRepository.existsByEmail(request.email()));

		String encodedPassword = passwordEncoder.encode(request.password());

		Member member = Member.create(request.email(), encodedPassword, request.name());

		writeWithUniqueEmail(() -> memberRepository.saveAndFlush(member));

		return MemberResponse.from(member);
	}
}
