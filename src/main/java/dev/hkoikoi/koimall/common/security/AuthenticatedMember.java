package dev.hkoikoi.koimall.common.security;

public record AuthenticatedMember(

	Long memberId,
	String role
) {
}
