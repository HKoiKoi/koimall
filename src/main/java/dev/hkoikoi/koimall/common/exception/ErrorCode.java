package dev.hkoikoi.koimall.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	// 공통 (COMMON)
	COMMON_001(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
	COMMON_002(HttpStatus.BAD_REQUEST, "요청 본문을 읽을 수 없습니다."),
	COMMON_003(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
	COMMON_004(HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
	COMMON_005(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
	COMMON_006(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 Content-Type입니다."),
	COMMON_007(HttpStatus.NOT_ACCEPTABLE, "지원하지 않는 응답 형식입니다."),

	// 인증 (AUTH)
	AUTH_001(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
	AUTH_002(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
	AUTH_003(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),

	// 회원 (MEMBER)
	MEMBER_001(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),

	// 상품 (PRODUCT)
	PRODUCT_001(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
	PRODUCT_002(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없습니다."),
	PRODUCT_003(HttpStatus.CONFLICT, "이미 있는 카테고리 이름입니다."),
	PRODUCT_004(HttpStatus.CONFLICT, "판매 중지된 상품은 주문할 수 없습니다."),

	// 재고 (STOCK)
	STOCK_001(HttpStatus.CONFLICT, "재고가 부족합니다."),
	STOCK_002(HttpStatus.CONFLICT, "재고 수량은 0보다 작을 수 없습니다."),

	// 주문 (ORDER)
	ORDER_001(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."),
	ORDER_002(HttpStatus.CONFLICT, "이미 취소된 주문입니다."),
	ORDER_003(HttpStatus.BAD_REQUEST, "주문 상품이 올바르지 않습니다."),
	;

	private final HttpStatus status;
	private final String title;

	public String getCode() {
		return name().replace("_", "-");
	}
}
