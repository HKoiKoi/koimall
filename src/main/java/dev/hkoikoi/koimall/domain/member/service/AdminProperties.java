package dev.hkoikoi.koimall.domain.member.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("admin")
public record AdminProperties(

	String email,
	String password
) {

	@Override
	public String toString() {
		return "AdminProperties[email=" + email + "]";
	}
}
