package dev.hkoikoi.koimall.common.security;

import static org.assertj.core.api.Assertions.*;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtPropertiesTests {

	@Test
	@DisplayName("[ADR-0005] 비밀 키가 32바이트 미만이면 거부한다.")
	void rejectSecretWhenShorterThan32Bytes() {

		// given
		String secret = "short-secret-key";

		// when
		Throwable thrown = catchThrowable(() -> new JwtProperties(secret, Duration.ofMinutes(30)));

		// then
		assertThat(thrown)
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("32바이트");
	}
}