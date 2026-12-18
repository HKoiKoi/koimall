package dev.hkoikoi.koimall.common.response;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Import(ApiResponseTests.TestController.class)
@WebMvcTest(ApiResponseTests.TestController.class)
class ApiResponseTests {

	@Autowired
	private MockMvcTester mockMvcTester;

	@Test
	@DisplayName("요청이 성공하면 응답을 data로 감싼다.")
	void returnDataWrappedResponseWhenRequestSucceeds() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/success")
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("KoiKoi")
			);
	}

	@Test
	@DisplayName("목록을 요청하면 페이지 정보를 담아 data로 감싼다.")
	void returnPageResponseWhenListIsRequested() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/page")
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPathSatisfying("$.data.content",
				content -> assertThat(content).asArray().hasSize(2)
			)
			.hasPathSatisfying("$.data.content[0].name",
				name -> assertThat(name).isEqualTo("KoiKoi")
			)
			.hasPathSatisfying("$.data.content[1].name",
				name -> assertThat(name).isEqualTo("Hina")
			)
			.hasPathSatisfying("$.data.page",
				page -> assertThat(page).isEqualTo(1)
			)
			.hasPathSatisfying("$.data.size",
				size -> assertThat(size).isEqualTo(2)
			)
			.hasPathSatisfying("$.data.totalElements",
				totalElements -> assertThat(totalElements).isEqualTo(5)
			)
			.hasPathSatisfying("$.data.totalPages",
				totalPages -> assertThat(totalPages).isEqualTo(3)
			);
	}

	@Test
	@DisplayName("[ADR-0003] 시간은 ISO-8601 UTC 문자열로 직렬화한다.")
	void returnUtcStringWhenResponseContainsInstant() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri("/test/instant")
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPathSatisfying("$.data.createdAt",
				createdAt -> assertThat(createdAt).isEqualTo("2026-12-18T16:48:05Z")
			);
	}

	@RestController
	static class TestController {

		@GetMapping("/test/success")
		ApiResponse<TestResponse> success() {
			return ApiResponse.of(new TestResponse("KoiKoi"));
		}

		@GetMapping("/test/page")
		ApiResponse<PageResponse<TestResponse>> page() {

			List<TestResponse> content = List.of(
				new TestResponse("KoiKoi"),
				new TestResponse("Hina")
			);

			PageRequest pageRequest = PageRequest.of(1, 2);

			return ApiResponse.of(PageResponse.from(new PageImpl<>(content, pageRequest, 5)));
		}

		@GetMapping("/test/instant")
		ApiResponse<TestTimeResponse> instant() {
			return ApiResponse.of(new TestTimeResponse(Instant.parse("2026-12-18T16:48:05Z")));
		}
	}

	private record TestResponse(String name) {
	}

	private record TestTimeResponse(Instant createdAt) {
	}
}
