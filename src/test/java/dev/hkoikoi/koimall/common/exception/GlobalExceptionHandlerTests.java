package dev.hkoikoi.koimall.common.exception;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Import(GlobalExceptionHandlerTests.TestController.class)
@WebMvcTest(GlobalExceptionHandlerTests.TestController.class)
class GlobalExceptionHandlerTests {

	@Autowired
	private MockMvcTester mockMvcTester;

	private static void assertProblemDetail(
		MvcTestResult result,
		HttpStatus status,
		String code,
		String title,
		String detail
	) {
		assertThat(result)
			.hasStatus(status)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("""
				{"status": %d, "code": "%s", "title": "%s", "detail": "%s"}
				""".formatted(status.value(), code, title, detail));
	}

	@Test
	@DisplayName("비즈니스 예외가 발생하면 에러 코드에 정한 응답을 돌려준다.")
	void returnProblemDetailWhenBusinessExceptionIsThrown() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/business-exception")
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.CONFLICT, "STOCK-001", "재고가 부족합니다.", "남은 재고는 1개입니다.");
	}

	@Test
	@DisplayName("요청 값이 검증에 실패하면 COMMON-001로 응답한다.")
	void returnProblemDetailWhenRequestIsInvalid() {

		// given
		String request = """
			{"name": ""}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri("/test/validation-exception")
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.BAD_REQUEST, "COMMON-001", "입력값이 올바르지 않습니다.", "요청 값을 확인해 주세요.");

		assertThat(result)
			.bodyJson()
			.isLenientlyEqualTo("""
				{"errors": [{"field": "name", "message": "name은 필수입니다."}]}
				""");
	}

	@Test
	@DisplayName("요청 파라미터의 타입이 맞지 않으면 COMMON-001로 응답한다.")
	void returnProblemDetailWhenRequestParameterTypeIsMismatched() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/parameter?size=abc")
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.BAD_REQUEST, "COMMON-001", "입력값이 올바르지 않습니다.", "요청 값을 확인해 주세요.");

		assertThat(result)
			.bodyJson()
			.isLenientlyEqualTo("""
				{"errors": [{"field": "size", "message": "형식이 올바르지 않습니다."}]}
				""");
	}

	@Test
	@DisplayName("요청 파라미터가 검증에 실패하면 COMMON-001로 응답한다.")
	void returnProblemDetailWhenRequestParameterIsInvalid() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/parameter?size=0")
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.BAD_REQUEST, "COMMON-001", "입력값이 올바르지 않습니다.", "요청 값을 확인해 주세요.");

		assertThat(result)
			.bodyJson()
			.isLenientlyEqualTo("""
				{"errors": [{"field": "size", "message": "size는 1 이상이어야 합니다."}]}
				""");
	}

	@Test
	@DisplayName("요청 본문을 읽을 수 없으면 COMMON-002로 응답한다.")
	void returnProblemDetailWhenRequestBodyIsUnreadable() {

		// given
		String request = """
			{"name":
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri("/test/validation-exception")
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.BAD_REQUEST, "COMMON-002", "요청 본문을 읽을 수 없습니다.", "요청 본문의 형식을 확인해 주세요.");
	}

	@Test
	@DisplayName("예상하지 못한 예외가 발생하면 내부 정보 없이 COMMON-003으로 응답한다.")
	void returnProblemDetailWithoutInternalMessageWhenUnexpectedExceptionIsThrown() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/unexpected")
			.exchange();

		// then
		assertProblemDetail(
			result,
			HttpStatus.INTERNAL_SERVER_ERROR,
			"COMMON-003",
			"서버 내부 오류가 발생했습니다.",
			"잠시 후 다시 시도해 주세요."
		);

		assertThat(result)
			.bodyText()
			.doesNotContain("secret-internal-message", "IllegalStateException");
	}

	@Test
	@DisplayName("없는 경로를 요청하면 COMMON-004로 응답한다.")
	void returnProblemDetailWhenPathDoesNotExist() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/nothing")
			.exchange();

		// then
		assertProblemDetail(result, HttpStatus.NOT_FOUND, "COMMON-004", "요청한 경로를 찾을 수 없습니다.", "요청 주소를 확인해 주세요.");
	}

	@Test
	@DisplayName("지원하지 않는 메서드면 COMMON-005로 응답한다.")
	void returnProblemDetailWhenMethodIsNotSupported() {

		// when
		MvcTestResult result = mockMvcTester
			.delete().uri("/test/business-exception")
			.exchange();

		// then
		assertProblemDetail(
			result,
			HttpStatus.METHOD_NOT_ALLOWED,
			"COMMON-005",
			"지원하지 않는 요청 방식입니다.",
			"요청 메서드를 확인해 주세요."
		);

		assertThat(result)
			.hasHeader("Allow", "GET");
	}

	@Test
	@DisplayName("지원하지 않는 형식이면 COMMON-006으로 응답한다.")
	void returnProblemDetailWhenContentTypeIsNotSupported() {

		// when
		MvcTestResult result = mockMvcTester
			.post().uri("/test/validation-exception")
			.contentType(MediaType.TEXT_PLAIN)
			.content("name")
			.exchange();

		// then
		assertProblemDetail(
			result,
			HttpStatus.UNSUPPORTED_MEDIA_TYPE,
			"COMMON-006",
			"지원하지 않는 Content-Type입니다.",
			"요청 Content-Type을 확인해 주세요."
		);
	}

	@Test
	@DisplayName("받을 수 없는 응답 형식을 요청하면 COMMON-007로 응답한다.")
	void returnProblemDetailWhenResponseTypeIsNotAcceptable() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/body")
			.accept(MediaType.TEXT_XML)
			.exchange();

		// then
		assertProblemDetail(
			result,
			HttpStatus.NOT_ACCEPTABLE,
			"COMMON-007",
			"지원하지 않는 응답 형식입니다.",
			"Accept 헤더를 확인해 주세요."
		);
	}

	@RestController
	static class TestController {

		@GetMapping("/test/business-exception")
		void business() {
			throw new BusinessException(ErrorCode.STOCK_001, "남은 재고는 1개입니다.");
		}

		@PostMapping("/test/validation-exception")
		void validation(@Valid @RequestBody TestRequest request) {
		}

		@GetMapping("/test/unexpected")
		void unexpected() {
			throw new IllegalStateException("secret-internal-message");
		}

		@GetMapping("/test/parameter")
		void parameter(
			@RequestParam
			@Min(value = 1, message = "size는 1 이상이어야 합니다.")
			int size
		) {
		}

		@GetMapping("/test/body")
		TestRequest body() {
			return new TestRequest("name");
		}
	}

	private record TestRequest(
		@NotBlank(message = "name은 필수입니다.")
		String name
	) {
	}
}
