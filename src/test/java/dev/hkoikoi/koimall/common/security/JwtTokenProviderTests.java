package dev.hkoikoi.koimall.common.security;

import static org.assertj.core.api.Assertions.*;

import java.time.Duration;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class JwtTokenProviderTests {

	private final JwtProperties properties =
		new JwtProperties("test-only-secret-key-do-not-use-in-production", Duration.ofMinutes(30));

	private final JwtConfig config = new JwtConfig();

	private final SecretKey secretKey = config.jwtSecretKey(properties);

	private final JwtTokenProvider tokenProvider = new JwtTokenProvider(config.jwtEncoder(secretKey), properties);

	@Test
	@DisplayName("[ADR-0005] 토큰을 발급하면 회원 ID와 역할만 담는다.")
	void createTokenWithMemberIdAndRoleWhenIssued() {

		// given
		NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).build();

		// when
		AccessToken accessToken = tokenProvider.issue(1L, "USER");

		// then
		Jwt jwt = jwtDecoder.decode(accessToken.value());

		assertThat(jwt.getSubject()).isEqualTo("1");
		assertThat(jwt.getClaimAsString("role")).isEqualTo("USER");
		assertThat(jwt.getClaims()).containsOnlyKeys("sub", "role", "iat", "exp");
	}

	@Test
	@DisplayName("[ADR-0005] 토큰을 발급하면 30분 뒤에 만료된다.")
	void createTokenExpiringInThirtyMinutesWhenIssued() {

		// given
		NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).build();

		// when
		AccessToken accessToken = tokenProvider.issue(1L, "USER");

		// then
		Jwt jwt = jwtDecoder.decode(accessToken.value());

		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
		assertThat(accessToken.expiresIn()).isEqualTo(1800);
	}
}