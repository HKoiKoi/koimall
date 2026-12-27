package dev.hkoikoi.koimall.domain.member.dto;

import java.time.Instant;

import dev.hkoikoi.koimall.domain.member.entity.Member;
import dev.hkoikoi.koimall.domain.member.entity.MemberRole;

public record MemberResponse(

	Long memberId,
	String email,
	String name,
	MemberRole role,
	Instant createdAt
) {

	public static MemberResponse from(Member member) {
		return new MemberResponse(
			member.getId(),
			member.getEmail(),
			member.getName(),
			member.getRole(),
			member.getCreatedAt()
		);
	}
}
