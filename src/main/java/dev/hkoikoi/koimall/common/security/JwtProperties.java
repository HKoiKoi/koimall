package dev.hkoikoi.koimall.common.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("jwt")
public record JwtProperties(

	String secret,
	Duration expiration
) {

	private static final int MIN_SECRET_BYTES = 32;

	public JwtProperties {
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
			throw new IllegalArgumentException("jwt.secret은 " + MIN_SECRET_BYTES + "바이트 이상이어야 합니다.");
		}
	}

	@Override
	public String toString() {
		return "JwtProperties[expiration=" + expiration + "]";
	}
}
