package dev.hkoikoi.koimall.support;

import static org.assertj.core.api.Assertions.*;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;

public final class BusinessExceptionAssertions {

	private BusinessExceptionAssertions() {
	}

	public static void assertBusinessException(Throwable thrown, ErrorCode errorCode) {
		assertThat(thrown)
			.isInstanceOfSatisfying(
				BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(errorCode)
			);
	}
}
