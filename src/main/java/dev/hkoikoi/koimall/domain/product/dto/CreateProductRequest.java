package dev.hkoikoi.koimall.domain.product.dto;

import dev.hkoikoi.koimall.common.util.TextUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(

	@NotNull(message = "카테고리 ID는 필수입니다.")
	Long categoryId,

	@Size(max = 100, message = "상품명은 최대 100자까지 가능합니다.")
	@NotBlank(message = "상품명은 필수입니다.")
	String name,

	@Size(max = 5000, message = "상품 설명은 최대 5000자까지 가능합니다.")
	String description,

	@NotNull(message = "상품 가격은 필수입니다.")
	@Positive(message = "상품 가격은 1원 이상이어야 합니다.")
	Long price,

	@NotNull(message = "초기 재고는 필수입니다.")
	@PositiveOrZero(message = "초기 재고는 0 이상이어야 합니다.")
	Integer initialStock
) {

	public CreateProductRequest {
		
		name = TextUtils.trim(name);
		description = TextUtils.trimToNull(description);
	}
}
