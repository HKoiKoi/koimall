package dev.hkoikoi.koimall.common.security;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties jwtProperties;

	public AccessToken issue(Long memberId, String role) {

		Instant now = Instant.now();

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

		JwtClaimsSet claimsSet = JwtClaimsSet.builder()
			.subject(String.valueOf(memberId))
			.claim("role", role)
			.issuedAt(now)
			.expiresAt(now.plus(jwtProperties.expiration()))
			.build();

		String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claimsSet)).getTokenValue();

		return AccessToken.of(value, jwtProperties.expiration().toSeconds());
	}
}
