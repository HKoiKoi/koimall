package dev.hkoikoi.koimall.common.security;

public record AccessToken(

	String value,
	long expiresIn
) {

	public static AccessToken of(String value, long expiresIn) {
		return new AccessToken(value, expiresIn);
	}
}
