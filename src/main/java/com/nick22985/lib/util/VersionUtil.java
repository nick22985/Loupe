package com.nick22985.lib.util;

import java.util.Locale;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class VersionUtil {
	private VersionUtil() {
	}

	public static String base(String version) {
		String trimmed = version.trim();
		if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
			trimmed = trimmed.substring(1);
		}
		int plus = trimmed.indexOf('+');
		return plus < 0 ? trimmed : trimmed.substring(0, plus);
	}

	public static String build(String version) {
		int plus = version.indexOf('+');
		return plus < 0 ? "" : version.substring(plus + 1).trim();
	}

	public static boolean prerelease(String version) {
		return VersionUtil.base(version).indexOf('-') >= 0;
	}

	public static boolean newer(String candidate, String current) {
		return VersionUtil.compare(candidate, current) > 0;
	}

	public static int compare(String a, String b) {
		String left = VersionUtil.base(a);
		String right = VersionUtil.base(b);
		int leftDash = left.indexOf('-');
		int rightDash = right.indexOf('-');
		String[] leftCore = (leftDash < 0 ? left : left.substring(0, leftDash)).split("\\.");
		String[] rightCore = (rightDash < 0 ? right : right.substring(0, rightDash)).split("\\.");
		for (int i = 0; i < Math.max(leftCore.length, rightCore.length); i++) {
			int result = VersionUtil.compareParts(i < leftCore.length ? leftCore[i] : "0", i < rightCore.length ? rightCore[i] : "0");
			if (result != 0) {
				return result;
			}
		}
		if (leftDash < 0 || rightDash < 0) {
			return Boolean.compare(leftDash < 0, rightDash < 0);
		}
		String[] leftPre = left.substring(leftDash + 1).split("\\.");
		String[] rightPre = right.substring(rightDash + 1).split("\\.");
		for (int i = 0; i < Math.min(leftPre.length, rightPre.length); i++) {
			int result = VersionUtil.compareParts(leftPre[i], rightPre[i]);
			if (result != 0) {
				return result;
			}
		}
		return Integer.compare(leftPre.length, rightPre.length);
	}

	private static int compareParts(String a, String b) {
		boolean leftNumber = VersionUtil.numeric(a);
		boolean rightNumber = VersionUtil.numeric(b);
		if (leftNumber && rightNumber) {
			return Long.compare(Long.parseLong(a), Long.parseLong(b));
		}
		if (leftNumber != rightNumber) {
			return leftNumber ? -1 : 1;
		}
		return a.toLowerCase(Locale.ROOT).compareTo(b.toLowerCase(Locale.ROOT));
	}

	private static boolean numeric(String part) {
		if (part.isEmpty() || part.length() > 18) {
			return false;
		}
		for (int i = 0; i < part.length(); i++) {
			if (!Character.isDigit(part.charAt(i))) {
				return false;
			}
		}
		return true;
	}
}
