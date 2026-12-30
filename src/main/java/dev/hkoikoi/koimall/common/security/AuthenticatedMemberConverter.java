package dev.hkoikoi.koimall.common.security;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public class AuthenticatedMemberConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	@Override
	public AbstractAuthenticationToken convert(@NonNull Jwt source) {

		String role = source.getClaimAsString("role");
		AuthenticatedMember member = new AuthenticatedMember(Long.valueOf(source.getSubject()), role);

		return UsernamePasswordAuthenticationToken.authenticated(
			member, source, List.of(new SimpleGrantedAuthority("ROLE_" + role))
		);
	}
}
