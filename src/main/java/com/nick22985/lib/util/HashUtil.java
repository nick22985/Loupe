package com.nick22985.lib.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class HashUtil {
	private static final String ALGORITHM = "SHA-256";

	private HashUtil() {
	}

	public static MessageDigest digest() {
		try {
			return MessageDigest.getInstance(ALGORITHM);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public static long value(MessageDigest digest) {
		byte[] bytes = digest.digest();
		long out = 0;
		for (int i = 0; i < Long.BYTES; i++) {
			out = out << 8 | bytes[i] & 0xFF;
		}
		return out;
	}

	public static long hash(byte[] bytes) {
		MessageDigest digest = HashUtil.digest();
		digest.update(bytes);
		return HashUtil.value(digest);
	}
}
