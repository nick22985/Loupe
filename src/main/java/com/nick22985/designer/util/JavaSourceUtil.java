package com.nick22985.designer.util;

import java.util.Locale;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class JavaSourceUtil {
	private static final Set<String> KEYWORDS = Set.of("abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false", "null", "var", "record", "yield", "sealed", "permits", "_");

	private JavaSourceUtil() {
	}

	public static String quote(String value) {
		StringBuilder out = new StringBuilder("\"");
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"':
					out.append("\\\"");
					break;
				case '\\':
					out.append("\\\\");
					break;
				case '\n':
					out.append("\\n");
					break;
				case '\r':
					out.append("\\r");
					break;
				case '\t':
					out.append("\\t");
					break;
				default:
					if (c < 0x20 || c > 0x7E) {
						out.append(String.format(Locale.ROOT, "\\u%04X", (int) c));
					} else {
						out.append(c);
					}
			}
		}
		return out.append('"').toString();
	}

	public static String member(String key) {
		String name = JavaSourceUtil.words(key, false);
		if (name.isEmpty()) {
			return "value";
		}
		if (Character.isDigit(name.charAt(0))) {
			name = "_" + name;
		}
		return KEYWORDS.contains(name) ? name + "Value" : name;
	}

	public static String type(String key) {
		String name = JavaSourceUtil.words(key, true);
		if (name.isEmpty()) {
			return "Custom";
		}
		return Character.isDigit(name.charAt(0)) ? "_" + name : name;
	}

	public static String singular(String key) {
		String name = JavaSourceUtil.type(key);
		String lower = name.toLowerCase(Locale.ROOT);
		if (lower.endsWith("ies") && name.length() > 3) {
			return name.substring(0, name.length() - 3) + "y";
		}
		if (lower.endsWith("s") && !lower.endsWith("ss") && name.length() > 1) {
			return name.substring(0, name.length() - 1);
		}
		return name + "Entry";
	}

	public static String constant(String key) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < key.length(); i++) {
			char c = key.charAt(i);
			if (Character.isUpperCase(c) && i > 0 && Character.isLowerCase(key.charAt(i - 1))) {
				out.append('_');
			}
			out.append(Character.isLetterOrDigit(c) ? Character.toUpperCase(c) : '_');
		}
		return out.toString();
	}

	public static String unique(String name, Set<String> taken) {
		String out = name;
		int number = 2;
		while (!taken.add(out)) {
			out = name + number++;
		}
		return out;
	}

	private static String words(String key, boolean capitalFirst) {
		StringBuilder out = new StringBuilder();
		boolean upper = capitalFirst;
		for (int i = 0; i < key.length(); i++) {
			char c = key.charAt(i);
			if (!Character.isLetterOrDigit(c) || c > 0x7E) {
				upper = out.length() > 0 || capitalFirst;
				continue;
			}
			if (out.length() == 0) {
				out.append(capitalFirst ? Character.toUpperCase(c) : Character.toLowerCase(c));
			} else {
				out.append(upper ? Character.toUpperCase(c) : c);
			}
			upper = false;
		}
		return out.toString();
	}
}
