package dev.hkoikoi.koimall.common.exception;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(BusinessException.class)
	public ProblemDetail handleBusiness(BusinessException ex) {

		ErrorCode errorCode = ex.getErrorCode();

		log.warn("[BusinessException] code: {}, detail: {}", errorCode.getCode(), ex.getMessage());

		return toProblemDetail(errorCode, ex.getMessage());
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
		@NonNull MethodArgumentNotValidException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		ErrorCode errorCode = ErrorCode.COMMON_001;

		List<FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
			.map(error -> FieldErrorDetail.of(error.getField(), error.getDefaultMessage()))
			.toList();

		log.warn(
			"[MethodArgumentNotValidException] code: {}, fields: {}",
			errorCode.getCode(),
			errors.stream()
				.map(FieldErrorDetail::field)
				.toList()
		);

		ProblemDetail problemDetail = toProblemDetail(errorCode, "요청 값을 확인해 주세요.");

		problemDetail.setProperty("errors", errors);

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleTypeMismatch(
		@NonNull TypeMismatchException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		ErrorCode errorCode = ErrorCode.COMMON_001;

		String field = ex instanceof MethodArgumentTypeMismatchException mismatchException
			? mismatchException.getName()
			: ex.getPropertyName();

		log.warn("[TypeMismatchException code: {}, field: {}]", errorCode.getCode(), field);

		ProblemDetail problemDetail = toProblemDetail(errorCode, "요청 값을 확인해 주세요.");

		problemDetail.setProperty("errors", List.of(FieldErrorDetail.of(field, "형식이 올바르지 않습니다.")));

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
		@NonNull HandlerMethodValidationException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		ErrorCode errorCode = ErrorCode.COMMON_001;

		List<FieldErrorDetail> errors = ex.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> FieldErrorDetail.of(
					result.getMethodParameter().getParameterName(),
					error.getDefaultMessage()))
			)
			.toList();

		log.warn("[HandlerMethodValidationException] code: {}, fields: {}",
			errorCode.getCode(),
			errors.stream()
				.map(FieldErrorDetail::field).toList()
		);

		ProblemDetail problemDetail = toProblemDetail(errorCode, "요청 값을 확인해 주세요.");

		problemDetail.setProperty("errors", errors);

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
		@NonNull HttpMessageNotReadableException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		ErrorCode errorCode = ErrorCode.COMMON_002;

		log.warn("[HttpMessageNotReadableException] code: {}", errorCode.getCode());

		ProblemDetail problemDetail = toProblemDetail(errorCode, "요청 본문의 형식을 확인해 주세요.");

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex) {

		ErrorCode errorCode = ErrorCode.COMMON_003;

		log.error("[UnexpectedException] ", ex);

		return toProblemDetail(errorCode, "잠시 후 다시 시도해 주세요.");
	}

	private ProblemDetail toProblemDetail(ErrorCode errorCode, String detail) {

		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), detail);

		problemDetail.setTitle(errorCode.getTitle());
		problemDetail.setProperty("code", errorCode.getCode());

		return problemDetail;
	}
}
