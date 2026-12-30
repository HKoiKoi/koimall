package dev.hkoikoi.koimall.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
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
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

	private static final String MEMBERS = "/api/v1/members";
	private static final String LOGIN = "/api/v1/auth/login";
	private static final String CATEGORIES = "/api/v1/categories";
	private static final String CATEGORY = CATEGORIES + "/*";
	private static final String PRODUCTS = "/api/v1/products";
	private static final String PRODUCT = PRODUCTS + "/*";
	private static final String PRODUCT_STOP = PRODUCT + "/stop";
	private static final String PRODUCT_STOCK = PRODUCT + "/stock";

	private final SecurityErrorHandler securityErrorHandler;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

		httpSecurity
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(HttpMethod.POST, MEMBERS, LOGIN).permitAll()
				.requestMatchers(HttpMethod.GET, CATEGORIES, PRODUCTS, PRODUCT, PRODUCT_STOCK).permitAll()
				.requestMatchers(HttpMethod.POST, CATEGORIES, PRODUCTS, PRODUCT_STOP).hasRole("ADMIN")
				.requestMatchers(HttpMethod.PATCH, CATEGORY, PRODUCT, PRODUCT_STOCK).hasRole("ADMIN")
				.anyRequest().authenticated()
			)
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(Customizer.withDefaults())
				.authenticationEntryPoint(securityErrorHandler)
				.accessDeniedHandler(securityErrorHandler)
			)
			.exceptionHandling(exception -> exception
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
