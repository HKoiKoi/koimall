package dev.hkoikoi.koimall.common.util;

import java.util.Optional;
import java.util.function.Predicate;

public final class TextUtils {

	private TextUtils() {
	}

	public static String trim(String value) {
		return Optional.ofNullable(value)
			.map(String::trim)
			.orElse(null);
	}

	public static String trimToNull(String value) {
		return Optional.ofNullable(value)
			.filter(Predicate.not(String::isBlank))
			.map(String::trim)
			.orElse(null);
	}
}
