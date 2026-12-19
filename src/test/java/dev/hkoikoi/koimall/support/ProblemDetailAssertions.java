package dev.hkoikoi.koimall.support;

import static org.assertj.core.api.Assertions.*;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import dev.hkoikoi.koimall.common.exception.ErrorCode;

public final class ProblemDetailAssertions {

	private ProblemDetailAssertions() {
	}

	public static void assertProblemDetail(MvcTestResult result, ErrorCode errorCode) {
		assertThat(result)
			.hasStatus(errorCode.getStatus())
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo(errorCode.getCode()))
			.hasPathSatisfying("$.title", title -> assertThat(title).isEqualTo(errorCode.getTitle()));
	}
}
