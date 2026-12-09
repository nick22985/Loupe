package com.nick22985.lib.util;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class JvmUtil {
	private JvmUtil() {
	}

	public static List<String> flags(List<String> arguments) {
		List<String> flags = new ArrayList<>();
		for (String argument : arguments) {
			if (argument.startsWith("-X") && !argument.contains("/") && !argument.contains("\\")) {
				flags.add(argument);
			}
		}
		return flags;
	}

	public static List<String> flags() {
		return JvmUtil.flags(ManagementFactory.getRuntimeMXBean().getInputArguments());
	}

	public static List<String> collectors() {
		List<String> collectors = new ArrayList<>();
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			collectors.add(bean.getName());
		}
		return collectors;
	}
}
