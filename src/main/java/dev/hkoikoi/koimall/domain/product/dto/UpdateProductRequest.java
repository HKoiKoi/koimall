package dev.hkoikoi.koimall.domain.product.dto;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateProductRequest(

	Long categoryId,

	@Size(min = 1, max = 100, message = "상품명은 1자 이상 100자 이하여야 합니다.")
	String name,

	@Size(max = 5000, message = "상품 설명은 최대 5000자까지 가능합니다.")
	String description,

	@Positive(message = "상품 가격은 1원 이상이어야 합니다.")
	Long price
) {

	public UpdateProductRequest {
		name = TextUtils.trim(name);
		description = TextUtils.trim(description);
	}
}
