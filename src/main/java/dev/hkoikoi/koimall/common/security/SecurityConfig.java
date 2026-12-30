package dev.hkoikoi.koimall.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

	private final SecurityErrorHandler securityErrorHandler;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

		httpSecurity
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(authorize ->
				authorize.anyRequest().permitAll()    // TODO: 현재는 모든 요청을 허용하도록 설정되어 있음. 추후 인증/인가 로직 구현 필요
			)
			.oauth2ResourceServer(oauth2 ->
				oauth2
					.jwt(Customizer.withDefaults())
					.authenticationEntryPoint(securityErrorHandler)
					.accessDeniedHandler(securityErrorHandler)
			)
			.exceptionHandling(exception ->
				exception
					.authenticationEntryPoint(securityErrorHandler)
					.accessDeniedHandler(securityErrorHandler)
			);

		return httpSecurity.build();
	}

	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter() {

		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();

		authorities.setAuthoritiesClaimName("role");
		authorities.setAuthorityPrefix("ROLE_");

		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);

		return converter;
	}
}
