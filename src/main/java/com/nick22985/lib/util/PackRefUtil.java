package com.nick22985.lib.util;

import com.nick22985.lib.json.JsonException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackRefUtil {
	public static final List<String> FOLDERS = List.of("atlases", "blockstates", "equipment", "font", "items", "lang", "models", "particles", "post_effect", "shaders", "sounds", "texts", "textures", "waypoint_style");
	public static final String SOUNDS = "sounds.json";

	private PackRefUtil() {
	}

	public static List<String> refs(String path, Object root) {
		String local = path.substring(path.indexOf(':') + 1);
		Set<String> out = new LinkedHashSet<>();
		if (local.equals(SOUNDS)) {
			PackRefUtil.sounds(root, out);
			return List.copyOf(out);
		}
		int slash = local.indexOf('/');
		String folder = slash < 0 ? local : local.substring(0, slash);
		switch (folder) {
			case "models" -> PackRefUtil.model(root, out);
			case "items", "blockstates" -> PackRefUtil.walk(root, folder.equals("items"), out);
			case "atlases" -> PackRefUtil.atlas(root, out);
			case "font" -> PackRefUtil.font(root, out);
			case "particles" -> PackRefUtil.particle(root, out);
			case "equipment" -> PackRefUtil.equipment(root, out);
			default -> {
			}
		}
		out.remove(path);
		return List.copyOf(out);
	}

	public static String error(String text, JsonException error) {
		int cursor = Math.max(0, Math.min(error.cursor(), text.length()));
		int line = 1;
		int column = 1;
		for (int i = 0; i < cursor; i++) {
			if (text.charAt(i) == '\n') {
				line++;
				column = 1;
			} else {
				column++;
			}
		}
		String message = String.valueOf(error.getMessage());
		int at = message.lastIndexOf(" at position ");
		return line + ":" + column + ":" + (at < 0 ? message : message.substring(0, at));
	}

	public static Set<String> generated(Object atlas) {
		Set<String> out = new LinkedHashSet<>();
		if (!(atlas instanceof Map<?, ?> map) || !(map.get("sources") instanceof List<?> sources)) {
			return out;
		}
		for (Object item : sources) {
			if (!(item instanceof Map<?, ?> source) || !PackRefUtil.type(source).equals("paletted_permutations") || !(source.get("textures") instanceof List<?> textures)
				|| !(source.get("permutations") instanceof Map<?, ?> permutations)) {
				continue;
			}
			String separator = source.get("separator") instanceof String text ? text : "_";
			for (Object texture : textures) {
				if (!(texture instanceof String id)) {
					continue;
				}
				for (Object suffix : permutations.keySet()) {
					out.add(PackRefUtil.texture(id + separator + suffix));
				}
			}
		}
		return out;
	}

	public static String texture(String id) {
		return PackRefUtil.resource(id, "textures/", ".png");
	}

	public static String model(String id) {
		return PackRefUtil.resource(id, "models/", ".json");
	}

	public static String resource(String id, String prefix, String suffix) {
		int colon = id.indexOf(':');
		String namespace = colon < 0 ? "minecraft" : id.substring(0, colon);
		return namespace + ":" + prefix + id.substring(colon + 1) + suffix;
	}

	public static boolean validNamespace(String namespace) {
		if (namespace.isEmpty()) {
			return false;
		}
		for (int i = 0; i < namespace.length(); i++) {
			char c = namespace.charAt(i);
			if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.')) {
				return false;
			}
		}
		return true;
	}

	public static boolean validPath(String path) {
		for (int i = 0; i < path.length(); i++) {
			char c = path.charAt(i);
			if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.' || c == '/')) {
				return false;
			}
		}
		return !path.isEmpty();
	}

	private static void model(Object root, Set<String> out) {
		if (!(root instanceof Map<?, ?> map)) {
			return;
		}
		if (map.get("parent") instanceof String parent && !parent.isEmpty() && !parent.substring(parent.indexOf(':') + 1).startsWith("builtin/")) {
			out.add(PackRefUtil.model(parent));
		}
		if (map.get("textures") instanceof Map<?, ?> textures) {
			for (Object value : textures.values()) {
				String id = value instanceof Map<?, ?> sprite ? PackRefUtil.string(sprite.get("sprite")) : PackRefUtil.string(value);
				if (id != null && !id.isEmpty() && !id.startsWith("#")) {
					out.add(PackRefUtil.texture(id));
				}
			}
		}
		if (map.get("overrides") instanceof List<?> overrides) {
			for (Object override : overrides) {
				if (override instanceof Map<?, ?> entry && entry.get("model") instanceof String id) {
					out.add(PackRefUtil.model(id));
				}
			}
		}
	}

	private static void walk(Object node, boolean items, Set<String> out) {
		if (node instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				if (entry.getValue() instanceof String id && (entry.getKey().equals("model") || items && entry.getKey().equals("base"))) {
					out.add(PackRefUtil.model(id));
				} else {
					PackRefUtil.walk(entry.getValue(), items, out);
				}
			}
		} else if (node instanceof List<?> list) {
			for (Object item : list) {
				PackRefUtil.walk(item, items, out);
			}
		}
	}

	private static void atlas(Object root, Set<String> out) {
		if (!(root instanceof Map<?, ?> map) || !(map.get("sources") instanceof List<?> sources)) {
			return;
		}
		for (Object item : sources) {
			if (!(item instanceof Map<?, ?> source)) {
				continue;
			}
			String type = PackRefUtil.type(source);
			if (type.equals("single") && source.get("resource") instanceof String id) {
				out.add(PackRefUtil.texture(id));
			} else if (type.equals("paletted_permutations")) {
				List<Object> ids = new ArrayList<>();
				if (source.get("textures") instanceof List<?> textures) {
					ids.addAll(textures);
				}
				ids.add(source.get("palette_key"));
				if (source.get("permutations") instanceof Map<?, ?> permutations) {
					ids.addAll(permutations.values());
				}
				for (Object id : ids) {
					if (id instanceof String text) {
						out.add(PackRefUtil.texture(text));
					}
				}
			}
		}
	}

	private static void font(Object root, Set<String> out) {
		if (!(root instanceof Map<?, ?> map) || !(map.get("providers") instanceof List<?> providers)) {
			return;
		}
		for (Object item : providers) {
			if (!(item instanceof Map<?, ?> provider)) {
				continue;
			}
			switch (PackRefUtil.type(provider)) {
				case "bitmap" -> {
					if (provider.get("file") instanceof String file) {
						out.add(PackRefUtil.resource(file, "textures/", ""));
					}
				}
				case "ttf" -> {
					if (provider.get("file") instanceof String file) {
						out.add(PackRefUtil.resource(file, "font/", ""));
					}
				}
				case "reference" -> {
					if (provider.get("id") instanceof String id) {
						out.add(PackRefUtil.resource(id, "font/", ".json"));
					}
				}
				case "unihex" -> {
					if (provider.get("hex_file") instanceof String file) {
						out.add(PackRefUtil.resource(file, "", ""));
					}
				}
				default -> {
				}
			}
		}
	}

	private static void particle(Object root, Set<String> out) {
		if (root instanceof Map<?, ?> map && map.get("textures") instanceof List<?> textures) {
			for (Object texture : textures) {
				if (texture instanceof String id) {
					out.add(PackRefUtil.resource(id, "textures/particle/", ".png"));
				}
			}
		}
	}

	private static void equipment(Object root, Set<String> out) {
		if (!(root instanceof Map<?, ?> map) || !(map.get("layers") instanceof Map<?, ?> layers)) {
			return;
		}
		for (Map.Entry<?, ?> entry : layers.entrySet()) {
			if (!(entry.getValue() instanceof List<?> list)) {
				continue;
			}
			for (Object layer : list) {
				if (layer instanceof Map<?, ?> values && values.get("texture") instanceof String id) {
					out.add(PackRefUtil.resource(id, "textures/entity/equipment/" + entry.getKey() + "/", ".png"));
				}
			}
		}
	}

	private static void sounds(Object root, Set<String> out) {
		if (!(root instanceof Map<?, ?> events)) {
			return;
		}
		for (Object value : events.values()) {
			if (!(value instanceof Map<?, ?> definition) || !(definition.get("sounds") instanceof List<?> sounds)) {
				continue;
			}
			for (Object sound : sounds) {
				String name = PackRefUtil.soundFile(sound);
				if (name != null) {
					out.add(PackRefUtil.resource(name, "sounds/", ".ogg"));
				}
			}
		}
	}

	public static String soundFile(Object sound) {
		if (sound instanceof String name) {
			return name;
		}
		if (sound instanceof Map<?, ?> entry && entry.get("name") instanceof String name && !String.valueOf(entry.get("type")).equals("event")) {
			return name;
		}
		return null;
	}

	private static String type(Map<?, ?> map) {
		String type = String.valueOf(map.get("type"));
		return type.startsWith("minecraft:") ? type.substring("minecraft:".length()) : type;
	}

	private static String string(Object value) {
		return value instanceof String text ? text : null;
	}
}
