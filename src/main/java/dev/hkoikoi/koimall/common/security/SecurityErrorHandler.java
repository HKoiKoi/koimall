package dev.hkoikoi.koimall.common.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.NonNull;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final JsonMapper jsonMapper;

	@Override
	public void commence(
		@NonNull HttpServletRequest request,
		@NonNull HttpServletResponse response,
		@NonNull AuthenticationException authException
	) throws IOException, ServletException {
		write(response, ErrorCode.AUTH_001, "로그인한 뒤 다시 시도해 주세요.");
	}

	@Override
	public void handle(
		@NonNull HttpServletRequest request,
		@NonNull HttpServletResponse response,
		@NonNull AccessDeniedException accessDeniedException
	) throws IOException, ServletException {
		write(response, ErrorCode.AUTH_002, "이 작업을 할 권한이 없습니다.");
	}

	private void write(HttpServletResponse response, ErrorCode errorCode, String detail) throws IOException {

		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), detail);

		problemDetail.setTitle(errorCode.getTitle());
		problemDetail.setProperty("code", errorCode.getCode());

		response.setStatus(errorCode.getStatus().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());

		jsonMapper.writeValue(response.getWriter(), problemDetail);
	}
}
