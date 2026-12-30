package dev.hkoikoi.koimall.common.exception;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static ProblemDetail toProblemDetail(ErrorCode errorCode, String detail) {

		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), detail);

		problemDetail.setTitle(errorCode.getTitle());
		problemDetail.setProperty("code", errorCode.getCode());

		return problemDetail;
	}

	@ExceptionHandler(BusinessException.class)
	public ProblemDetail handleBusiness(BusinessException ex) {

		ErrorCode errorCode = ex.getErrorCode();

		log.warn("[BusinessException] code: {}, detail: {}", errorCode.getCode(), ex.getMessage());

		return toProblemDetail(errorCode, ex.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
		MethodArgumentNotValidException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		List<FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
			.map(error -> FieldErrorDetail.of(error.getField(), error.getDefaultMessage()))
			.toList();

		return handleValidationFailure(ex, headers, status, request, errors);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(
		@NonNull TypeMismatchException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		String field = ex instanceof MethodArgumentTypeMismatchException mismatchException
			? mismatchException.getName()
			: ex.getPropertyName();

		return handleValidationFailure(
			ex,
			headers,
			status,
			request,
			List.of(FieldErrorDetail.of(field, "형식이 올바르지 않습니다."))
		);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(
		HandlerMethodValidationException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {

		List<FieldErrorDetail> errors = ex.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> FieldErrorDetail.of(
					result.getMethodParameter().getParameterName(),
					error.getDefaultMessage()))
			)
			.toList();

		return handleValidationFailure(ex, headers, status, request, errors);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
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

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(
		@NonNull NoResourceFoundException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {
		return handleRequestFailure(ex, ErrorCode.COMMON_004, "요청 주소를 확인해 주세요.", headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
		@NonNull HttpRequestMethodNotSupportedException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {
		return handleRequestFailure(ex, ErrorCode.COMMON_005, "요청 메서드를 확인해 주세요.", headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
		@NonNull HttpMediaTypeNotSupportedException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {
		return handleRequestFailure(ex, ErrorCode.COMMON_006, "요청 Content-Type을 확인해 주세요.", headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotAcceptable(
		@NonNull HttpMediaTypeNotAcceptableException ex,
		@NonNull HttpHeaders headers,
		@NonNull HttpStatusCode status,
		@NonNull WebRequest request
	) {
		return handleRequestFailure(ex, ErrorCode.COMMON_007, "Accept 헤더를 확인해 주세요.", headers, status, request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public void handleAccessDenied(AccessDeniedException ex) {
		throw ex;    // SecurityErrorHandler에서 처리하도록 위임
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex) {

		ErrorCode errorCode = ErrorCode.COMMON_003;

		log.error("[UnexpectedException] ", ex);

		return toProblemDetail(errorCode, "잠시 후 다시 시도해 주세요.");
	}

	private ResponseEntity<Object> handleValidationFailure(
		Exception ex,
		HttpHeaders headers,
		HttpStatusCode status,
		WebRequest request,
		List<FieldErrorDetail> errors
	) {

		ErrorCode errorCode = ErrorCode.COMMON_001;

		log.warn(
			"[{}] code: {}, fields: {}",
			ex.getClass().getSimpleName(),
			errorCode.getCode(),
			errors.stream()
				.map(FieldErrorDetail::field)
				.toList()
		);

		ProblemDetail problemDetail = toProblemDetail(errorCode, "요청 값을 확인해 주세요.");

		problemDetail.setProperty("errors", errors);

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	private ResponseEntity<Object> handleRequestFailure(
		Exception ex,
		ErrorCode errorCode,
		String detail,
		HttpHeaders headers,
		HttpStatusCode status,
		WebRequest request
	) {

		log.warn("[{}] code: {}", ex.getClass().getSimpleName(), errorCode.getCode());

		ProblemDetail problemDetail = toProblemDetail(errorCode, detail);

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}
}
