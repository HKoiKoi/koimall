package dev.hkoikoi.koimall.domain.member.dto;

import dev.hkoikoi.koimall.common.security.AccessToken;

public record LoginResponse(

	String accessToken,
	String tokenType,
	long expiresIn
) {

	public static LoginResponse from(AccessToken accessToken) {
		return new LoginResponse(accessToken.value(), "Bearer", accessToken.expiresIn());
	}
}
