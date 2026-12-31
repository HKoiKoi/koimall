package dev.hkoikoi.koimall.domain.member.dto;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMemberRequest(

	@Size(max = 30, message = "이름은 1자 이상 30자 이하로 입력해야 합니다.")
	@NotBlank(message = "이름은 필수 입력 값입니다.")
	String name
) {

	public UpdateMemberRequest {
		name = TextUtils.trim(name);
	}
}
