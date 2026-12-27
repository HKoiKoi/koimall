package dev.hkoikoi.koimall.domain.product.dto;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

	@Size(max = 50, message = "카테고리 이름은 최대 50자까지 가능합니다.")
	@NotBlank(message = "카테고리 이름은 필수입니다.")
	String name
) {

	public CreateCategoryRequest {
		name = TextUtils.trim(name);
	}
}
