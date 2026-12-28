package dev.hkoikoi.koimall.domain.member.dto;

import java.util.Locale;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

	@NotBlank(message = "이메일은 필수 입력 값입니다.")
	String email,

	@NotBlank(message = "비밀번호는 필수 입력 값입니다.")
	String password
) {

	public LoginRequest {
		email = TextUtils.trim(email);
		email = email == null ? null : email.toLowerCase(Locale.ROOT);
	}

	@Override
	public String toString() {
		return "LoginRequest[email =" + email + "]";
	}
}
