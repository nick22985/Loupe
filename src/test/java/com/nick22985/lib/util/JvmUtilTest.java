package com.nick22985.lib.util;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
class JvmUtilTest {
	@Test
	void keepsOnlyJvmFlagsWithoutPaths() {
		List<String> arguments = List.of("-Xmx4G", "-XX:+UseG1GC", "-XX:HeapDumpPath=/home/demo/dumps", "-Djava.library.path=/opt/natives", "-Xss2M");
		assertEquals(List.of("-Xmx4G", "-XX:+UseG1GC", "-Xss2M"), JvmUtil.flags(arguments));
	}
}
