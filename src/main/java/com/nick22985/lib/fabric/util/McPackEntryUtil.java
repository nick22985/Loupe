package com.nick22985.lib.fabric.util;

import com.nick22985.lib.platform.PackFile;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.PackResources;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class McPackEntryUtil {
	public static final int LIMIT = 200_000;
	private static final int DEPTH = 2;

	private McPackEntryUtil() {
	}

	public static List<PackFile> entries(List<PackResources> packs) {
		List<PackFile> out = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		List<Path> roots = new ArrayList<>();
		for (PackResources pack : packs) {
			McPackEntryUtil.collect(pack, out, seen, roots, 0);
		}
		return out;
	}

	private static void collect(Object target, List<PackFile> out, Set<String> seen, List<Path> roots, int depth) {
		if (target == null || depth > DEPTH || out.size() >= LIMIT) {
			return;
		}
		List<Object> later = new ArrayList<>();
		for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
					continue;
				}
				Object value;
				try {
					field.setAccessible(true);
					value = field.get(target);
				} catch (IllegalAccessException | RuntimeException e) {
					continue;
				}
				if (value instanceof ZipFile zip) {
					McPackEntryUtil.zip(zip, out, seen);
				} else if (value instanceof File file) {
					McPackEntryUtil.file(file, out, seen, roots);
				} else if (value instanceof Path path) {
					McPackEntryUtil.path(path, out, seen, roots);
				} else if (value instanceof List<?> list) {
					for (Object item : list) {
						if (item instanceof PackResources) {
							later.add(item);
						}
					}
				} else if (value != null && value.getClass().getName().startsWith("net.minecraft.")) {
					later.add(value);
				}
			}
		}
		for (Object value : later) {
			McPackEntryUtil.collect(value, out, seen, roots, depth + 1);
		}
	}

	private static void zip(ZipFile zip, List<PackFile> out, Set<String> seen) {
		if (!seen.add(new File(zip.getName()).getAbsolutePath())) {
			return;
		}
		try {
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements() && out.size() < LIMIT) {
				ZipEntry entry = entries.nextElement();
				if (!entry.isDirectory()) {
					out.add(new PackFile(entry.getName(), Math.max(0, entry.getSize()), -1, -1, null, 0));
				}
			}
		} catch (IllegalStateException ignored) {
		}
	}

	private static void file(File file, List<PackFile> out, Set<String> seen, List<Path> roots) {
		if (file.isDirectory()) {
			McPackEntryUtil.path(file.toPath(), out, seen, roots);
			return;
		}
		if (!file.isFile() || seen.contains(file.getAbsolutePath())) {
			return;
		}
		try (ZipFile zip = new ZipFile(file)) {
			McPackEntryUtil.zip(zip, out, seen);
		} catch (IOException ignored) {
		}
	}

	private static void path(Path root, List<PackFile> out, Set<String> seen, List<Path> roots) {
		if (!Files.isDirectory(root)) {
			if (Files.isRegularFile(root) && root.getFileSystem() == FileSystems.getDefault()) {
				McPackEntryUtil.file(root.toFile(), out, seen, roots);
			}
			return;
		}
		Path absolute = root.toAbsolutePath().normalize();
		for (Path known : roots) {
			if (known.getFileSystem() == absolute.getFileSystem() && absolute.startsWith(known)) {
				return;
			}
		}
		roots.add(absolute);
		try (Stream<Path> walk = Files.walk(absolute)) {
			Iterator<Path> paths = walk.iterator();
			while (paths.hasNext() && out.size() < LIMIT) {
				Path path = paths.next();
				if (Files.isRegularFile(path)) {
					out.add(new PackFile(absolute.relativize(path).toString().replace('\\', '/'), Files.size(path), -1, -1, null, 0));
				}
			}
		} catch (IOException | RuntimeException ignored) {
		}
	}
}
