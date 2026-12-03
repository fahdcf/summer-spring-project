package com.b2bvista.backend.infrastructure.web;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ValidationExceptionHandler {

	private static final String MESSAGE = "Validation failed";

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ValidationErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
		Map<String, String> errors = exception.getBindingResult().getFieldErrors().stream()
			.collect(Collectors.toMap(
				fieldError -> fieldError.getField(),
				fieldError -> fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "Invalid value",
				(existing, replacement) -> existing,
				LinkedHashMap::new
			));

		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
			.body(new ValidationErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY.value(), MESSAGE, errors));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ValidationErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException exception) {
		Map<String, String> errors = new LinkedHashMap<>();
		String fieldName = resolveFieldName(exception);
		errors.put(fieldName, resolveMessage(exception));

		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
			.body(new ValidationErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY.value(), MESSAGE, errors));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<ValidationErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
		Map<String, String> errors = new LinkedHashMap<>();
		exception.getConstraintViolations().forEach(violation -> {
			String propertyPath = violation.getPropertyPath().toString();
			String fieldName = propertyPath.contains(".")
				? propertyPath.substring(propertyPath.lastIndexOf('.') + 1)
				: propertyPath;
			errors.put(fieldName, violation.getMessage());
		});

		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
			.body(new ValidationErrorResponse(HttpStatus.UNPROCESSABLE_ENTITY.value(), MESSAGE, errors));
	}

	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<ApiErrorResponse> handleResponseStatus(ResponseStatusException exception) {
		String code = exception.getStatusCode().value() == HttpStatus.CONFLICT.value()
			? "ONBOARDING_ALREADY_COMPLETED"
			: "REQUEST_FAILED";

		String reason = exception.getReason();
		if (reason != null && reason.matches("[A-Z]+(?:_[A-Z]+)+")) {
			code = reason;
		}
		return ResponseEntity.status(exception.getStatusCode())
			.body(new ApiErrorResponse(code));
	}

	private String resolveFieldName(HttpMessageNotReadableException exception) {
		Throwable cause = exception.getMostSpecificCause();
		while (cause != null) {
			if (hasMethod(cause, "getPath")) {
				return extractFieldName(cause).orElse("request");
			}
			cause = cause.getCause();
		}
		return "request";
	}

	private String resolveMessage(HttpMessageNotReadableException exception) {
		Throwable cause = exception.getMostSpecificCause();
		while (cause != null) {
			if (hasMethod(cause, "getPath")) {
				Optional<String> allowedValues = extractAllowedValues(cause);
				if (allowedValues.isPresent()) {
					return "must be one of " + allowedValues.get();
				}
				return "Invalid value";
			}
			cause = cause.getCause();
		}
		return "Malformed request";
	}

	private boolean hasMethod(Throwable throwable, String methodName) {
		for (Method method : throwable.getClass().getMethods()) {
			if (method.getName().equals(methodName)) {
				return true;
			}
		}
		return false;
	}

	private Optional<String> extractFieldName(Throwable invalidFormatException) {
		try {
			Method getPathMethod = invalidFormatException.getClass().getMethod("getPath");
			Object path = getPathMethod.invoke(invalidFormatException);
			if (path instanceof java.util.List<?> references && !references.isEmpty()) {
				Object firstReference = references.get(0);
				Method getFieldNameMethod = firstReference.getClass().getMethod("getFieldName");
				Object fieldName = getFieldNameMethod.invoke(firstReference);
				if (fieldName instanceof String text && !text.isBlank()) {
					return Optional.of(text);
				}
			}
		}
		catch (ReflectiveOperationException ignored) {
			return Optional.empty();
		}

		return Optional.empty();
	}

	private Optional<String> extractAllowedValues(Throwable invalidFormatException) {
		try {
			Method getTargetTypeMethod = invalidFormatException.getClass().getMethod("getTargetType");
			Object targetType = getTargetTypeMethod.invoke(invalidFormatException);
			if (targetType instanceof Class<?> targetClass && targetClass.isEnum()) {
				return Optional.of(Arrays.stream(targetClass.getEnumConstants())
					.map(Object::toString)
					.collect(Collectors.joining(", ")));
			}
		}
		catch (ReflectiveOperationException ignored) {
			return Optional.empty();
		}

		return Optional.empty();
	}

	public static class ValidationErrorResponse {

		private final int status;
		private final String message;
		private final Map<String, String> errors;

		public ValidationErrorResponse(int status, String message, Map<String, String> errors) {
			this.status = status;
			this.message = message;
			this.errors = errors;
		}

		public int getStatus() {
			return status;
		}

		public String getMessage() {
			return message;
		}

		public Map<String, String> getErrors() {
			return errors;
		}
	}

	public record ApiErrorResponse(String code) {
	}
}
