package dev.hkoikoi.koimall.domain.member.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.entity.MemberRole;
import dev.hkoikoi.koimall.domain.member.repository.MemberRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Transactional
class AdminInitializerTests extends IntegrationTestSupport {

	private static final String EMAIL = "admin@koimall.com";
	private static final String PASSWORD = "admin-password1!";

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private Validator validator;

	@Test
	@DisplayName("[MB-02] 관리자 계정을 비밀번호 해시와 함께 만든다.")
	void createAdminAccount() {

		// when
		initialize(EMAIL, PASSWORD);

		// then
		Member admin = memberRepository.findByEmail(EMAIL).orElseThrow();

		assertThat(admin.getRole()).isEqualTo(MemberRole.ADMIN);
		assertThat(admin.getName()).isEqualTo("KoiMall 관리자");
		assertThat(passwordEncoder.matches(PASSWORD, admin.getPassword())).isTrue();
	}

	@Test
	@DisplayName("두 번 실행해도 관리자 계정은 하나다.")
	void createAdminAccountOnlyOnce() {

		// when
		initialize(EMAIL, PASSWORD);
		initialize(EMAIL, PASSWORD);

		// then
		assertThat(memberRepository.count()).isEqualTo(1);
	}

	@Test
	@DisplayName("같은 이메일의 회원이 있으면 아무것도 바꾸지 않는다.")
	void keepExistingMember() {

		// given
		memberRepository.save(Member.create(EMAIL, "encoded", "회원"));

		// when
		initialize(EMAIL, PASSWORD);

		// then
		Member member = memberRepository.findByEmail(EMAIL).orElseThrow();

		assertThat(member.getRole()).isEqualTo(MemberRole.USER);
		assertThat(member.getPassword()).isEqualTo("encoded");
	}

	@Test
	@DisplayName("설정이 모두 비어 있으면 계정을 만들지 않는다.")
	void skipWhenNotConfigured() {

		// when
		initialize("", "");

		// then
		assertThat(memberRepository.count()).isZero();
	}

	@CsvSource({
		"admin@koimall.dev, ''",
		"'', admin-password1!",
		"not-email, admin-password1!",
		"admin@koimall.dev, short1!"
	})
	@DisplayName("설정이 하나만 있거나 가입 규칙에 맞지 않으면 실패한다.")
	@ParameterizedTest
	void rejectInvalidConfiguration(String email, String password) {

		// when & then
		assertThatExceptionOfType(ConstraintViolationException.class)
			.isThrownBy(() -> initialize(email, password));
		assertThat(memberRepository.count()).isZero();
	}

	private void initialize(String email, String password) {
		new AdminInitializer(memberRepository, validator, new AdminProperties(email, password), passwordEncoder)
			.run(new DefaultApplicationArguments());
	}
}