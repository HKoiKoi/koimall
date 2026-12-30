package dev.hkoikoi.koimall.domain.member.service;

import java.util.Set;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.entity.MemberRole;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
public class AdminInitializer implements ApplicationRunner {

	private static final String ADMIN_NAME = "KoiMall 관리자";

	private final MemberRepository memberRepository;

	private final Validator validator;
	private final AdminProperties adminProperties;
	private final PasswordEncoder passwordEncoder;

	@Override
	public void run(@NonNull ApplicationArguments args) {

		if (isNotConfigured()) {
			return;
		}

		createIfAbsent(validatedRequest());
	}

	private CreateMemberRequest validatedRequest() {

		CreateMemberRequest request = new CreateMemberRequest(
			adminProperties.email(), adminProperties.password(), ADMIN_NAME
		);

		Set<ConstraintViolation<CreateMemberRequest>> violations = validator.validate(request);

		if (!violations.isEmpty()) {
			throw new ConstraintViolationException("관리자 계정 설정이 올바르지 않습니다.", violations);
		}

		return request;
	}

	private void warnIfNotAdmin(Member member) {
		if (member.getRole() != MemberRole.ADMIN) {
			log.warn("관리자 이메일의 회원이 ADMIN이 아닙니다. memberId = {}", member.getId());
		}
	}

	private void createAdmin(CreateMemberRequest request) {

		String encodedPassword = passwordEncoder.encode(request.password());

		memberRepository.save(Member.createAdmin(request.email(), encodedPassword, request.name()));

		log.info("관리자 계정을 만들었습니다.");
	}

	private boolean isNotConfigured() {
		return !StringUtils.hasText(adminProperties.email()) && !StringUtils.hasText(adminProperties.password());
	}

	private void createIfAbsent(CreateMemberRequest request) {
		memberRepository.findByEmail(request.email())
			.ifPresentOrElse(
				this::warnIfNotAdmin, () -> createAdmin(request)
			);
	}
}
