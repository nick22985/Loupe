package com.nick22985.lib.util;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ErrorUtil {
	private ErrorUtil() {
	}

	public static Throwable unwrap(Throwable error) {
		Throwable current = error;
		while ((current instanceof CompletionException || current instanceof ExecutionException) && current.getCause() != null) {
			current = current.getCause();
		}
		return current;
	}

	public static Text message(Throwable error) {
		Throwable cause = unwrap(error);
		if (cause instanceof TextException) {
			return ((TextException) cause).reason();
		}
		if (cause == null) {
			return Text.translatable("nick22985lib.error.unknown");
		}
		return Text.literal(ErrorUtil.describe(cause));
	}

	public static String describe(Throwable error) {
		Throwable cause = unwrap(error);
		if (cause == null) {
			return "";
		}
		String message = cause.getMessage();
		return message == null || message.isEmpty() ? cause.getClass().getSimpleName() : message;
	}
}
