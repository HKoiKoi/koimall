package dev.hkoikoi.koimall.domain.member.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;
import dev.hkoikoi.koimall.domain.member.dto.LoginRequest;
import dev.hkoikoi.koimall.domain.member.dto.LoginResponse;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;

@Service
public class AuthService {

	private final MemberRepository memberRepository;

	private final PasswordEncoder passwordEncoder;
	private final JwtTokenProvider jwtTokenProvider;
	private final String dummyPasswordHash;

	public AuthService(
		MemberRepository memberRepository,
		PasswordEncoder passwordEncoder,
		JwtTokenProvider jwtTokenProvider
	) {
		this.memberRepository = memberRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenProvider = jwtTokenProvider;
		this.dummyPasswordHash = passwordEncoder.encode("dummy-password");
	}

	public LoginResponse login(LoginRequest request) {

		Optional<Member> member = memberRepository.findByEmail(request.email());

		String passwordHash = member
			.map(Member::getPassword)
			.orElse(dummyPasswordHash);
		boolean matched = passwordEncoder.matches(request.password(), passwordHash);

		if (member.isEmpty() || !matched) {
			throw new BusinessException(ErrorCode.AUTH_003);
		}

		Member foundMember = member.get();

		return LoginResponse.from(jwtTokenProvider.issue(foundMember.getId(), foundMember.getRole().name()));
	}
}
