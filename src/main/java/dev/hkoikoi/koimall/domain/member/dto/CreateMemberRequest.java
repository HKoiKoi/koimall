package dev.hkoikoi.koimall.domain.member.dto;

import java.util.Locale;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateMemberRequest(

	@Size(min = 1, max = 255, message = "이메일은 1자 이상 255자 이하로 입력해야 합니다.")
	@Email(message = "이메일 형식이 올바르지 않습니다.")
	@NotBlank(message = "이메일은 필수 입력 값입니다.")
	String email,

	@Size(min = 8, max = 72, message = "비밀번호는 8자 이상 72자 이하로 입력해야 합니다.")
	@Pattern(regexp = "^[!-~]*$", message = "비밀번호는 공백 없이 영문, 숫자, 특수문자만 쓸 수 있습니다.")
	@NotBlank(message = "비밀번호는 필수 입력 값입니다.")
	String password,

	@Size(max = 30, message = "이름은 1자 이상 30자 이하로 입력해야 합니다.")
	@NotBlank(message = "이름은 필수 입력 값입니다.")
	String name
) {

	public CreateMemberRequest {

		email = TextUtils.trim(email);
		email = email == null ? null : email.toLowerCase(Locale.ROOT);
		name = TextUtils.trim(name);
	}

	@Override
	public String toString() {
		return "CreateMemberRequest[email=" + email + ", name=" + name + "]";
	}
}
