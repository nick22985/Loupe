package com.nick22985.lib.fabric.util;

import com.nick22985.lib.platform.PacketField;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
//? if >=1.19.4
import net.minecraft.network.protocol.BundlePacket;
//? if >=1.20.5
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class McPacketUtil {
	private static final int VALUE_LIMIT = 300;
	private static final int ELEMENT_LIMIT = 32;
	private static final int DEPTH_LIMIT = 3;
	private static final int NODE_LIMIT = 400;
	private static final Object UNREADABLE = new Object();
	private static final String CUT = "...";

	private McPacketUtil() {
	}

	public static boolean bundle(Packet<?> packet) {
		//? if >=1.19.4 {
		return packet instanceof BundlePacket<?>;
		//?} else
		//return false;
	}

	public static List<Packet<?>> unbundle(Packet<?> packet) {
		//? if >=1.19.4 {
		if (packet instanceof BundlePacket<?> bundle) {
			List<Packet<?>> packets = new ArrayList<>();
			for (Packet<?> part : bundle.subPackets()) {
				packets.add(part);
			}
			return packets;
		}
		//?}
		return List.of(packet);
	}

	public static String unsignedCommand(Packet<?> packet) {
		//? if >=1.20.5 {
		if (packet instanceof ServerboundChatCommandPacket command) {
			return command.command();
		}
		//?}
		return null;
	}

	public static String name(Packet<?> packet) {
		//? if >=1.20.5 {
		return packet.type().id().toString();
		//?} else {
		/*String name = packet.getClass().getName();
		return name.substring(name.lastIndexOf('.') + 1);
		*///?}
	}

	public static List<PacketField> fields(Packet<?> packet) {
		if (McPacketUtil.bundle(packet)) {
			List<Packet<?>> parts = McPacketUtil.unbundle(packet);
			List<PacketField> names = new ArrayList<>();
			for (int i = 0; i < parts.size(); i++) {
				names.add(PacketField.of("[" + i + "]", McPacketUtil.name(parts.get(i))));
			}
			return List.of(new PacketField("packets", McPacketUtil.entries(parts.size()), names));
		}
		return McPacketUtil.children(packet, 0, new AtomicInteger(NODE_LIMIT));
	}

	private static List<PacketField> children(Object owner, int depth, AtomicInteger budget) {
		List<PacketField> fields = new ArrayList<>();
		for (Class<?> type = owner.getClass(); type != null && type != Object.class && type != Record.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers())) {
					continue;
				}
				if (budget.decrementAndGet() < 0) {
					fields.add(PacketField.of(CUT, ""));
					return fields;
				}
				fields.add(McPacketUtil.field(field.getName(), McPacketUtil.read(owner, field), depth, budget));
			}
		}
		return fields;
	}

	private static Object read(Object owner, Field field) {
		try {
			field.setAccessible(true);
			return field.get(owner);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return UNREADABLE;
		}
	}

	private static PacketField field(String name, Object value, int depth, AtomicInteger budget) {
		if (value instanceof Optional<?> optional) {
			value = optional.orElse(null);
		}
		if (value == null || value == UNREADABLE) {
			return PacketField.of(name, value == null ? "null" : "?");
		}
		if (value instanceof Component component) {
			return PacketField.of(name, McPacketUtil.cut(component.getString()));
		}
		boolean leaf = depth >= DEPTH_LIMIT || budget.get() <= 0;
		if (value instanceof Collection<?> collection) {
			return leaf ? PacketField.of(name, McPacketUtil.entries(collection.size())) : McPacketUtil.list(name, McPacketUtil.first(collection), collection.size(), depth, budget);
		}
		if (value instanceof Map<?, ?> map) {
			return leaf ? PacketField.of(name, McPacketUtil.entries(map.size())) : McPacketUtil.map(name, map, depth, budget);
		}
		if (value.getClass().isArray()) {
			int length = Array.getLength(value);
			if (leaf || value.getClass().getComponentType().isPrimitive()) {
				return PacketField.of(name, McPacketUtil.cut(McPacketUtil.describe(value)));
			}
			List<Object> elements = new ArrayList<>();
			for (int i = 0; i < Math.min(length, ELEMENT_LIMIT); i++) {
				elements.add(Array.get(value, i));
			}
			return McPacketUtil.list(name, elements, length, depth, budget);
		}
		if (!leaf && McPacketUtil.expandable(value)) {
			List<PacketField> children = McPacketUtil.children(value, depth + 1, budget);
			if (!children.isEmpty()) {
				return new PacketField(name, value.getClass().getSimpleName(), children);
			}
		}
		return PacketField.of(name, McPacketUtil.cut(String.valueOf(value)));
	}

	private static PacketField list(String name, List<?> elements, int size, int depth, AtomicInteger budget) {
		List<PacketField> children = new ArrayList<>();
		for (int i = 0; i < Math.min(elements.size(), ELEMENT_LIMIT); i++) {
			budget.decrementAndGet();
			children.add(McPacketUtil.field("[" + i + "]", elements.get(i), depth + 1, budget));
		}
		if (size > children.size()) {
			children.add(PacketField.of(CUT, McPacketUtil.more(size - children.size())));
		}
		return new PacketField(name, McPacketUtil.entries(size), children);
	}

	private static List<Object> first(Collection<?> collection) {
		List<Object> elements = new ArrayList<>();
		for (Object element : collection) {
			if (elements.size() >= ELEMENT_LIMIT) {
				break;
			}
			elements.add(element);
		}
		return elements;
	}

	private static PacketField map(String name, Map<?, ?> map, int depth, AtomicInteger budget) {
		List<PacketField> children = new ArrayList<>();
		for (Map.Entry<?, ?> entry : map.entrySet()) {
			if (children.size() >= ELEMENT_LIMIT) {
				children.add(PacketField.of(CUT, McPacketUtil.more(map.size() - ELEMENT_LIMIT)));
				break;
			}
			budget.decrementAndGet();
			children.add(McPacketUtil.field("[" + entry.getKey() + "]", entry.getValue(), depth + 1, budget));
		}
		return new PacketField(name, McPacketUtil.entries(map.size()), children);
	}

	private static boolean expandable(Object value) {
		Class<?> type = value.getClass();
		if (type.isRecord()) {
			return true;
		}
		if (type.isEnum() || type.isPrimitive() || value instanceof Number || value instanceof CharSequence || value instanceof Boolean || value instanceof Character) {
			return false;
		}
		try {
			return type.getMethod("toString").getDeclaringClass() == Object.class;
		} catch (NoSuchMethodException e) {
			return false;
		}
	}

	private static String entries(int size) {
		return size + (size == 1 ? " entry" : " entries");
	}

	private static String more(int count) {
		return count + " more";
	}

	private static String cut(String text) {
		return text.length() > VALUE_LIMIT ? text.substring(0, VALUE_LIMIT) + CUT : text;
	}

	private static String describe(Object value) {
		if (value == null) {
			return "null";
		}
		if (!value.getClass().isArray()) {
			return String.valueOf(value);
		}
		int length = Array.getLength(value);
		StringBuilder out = new StringBuilder("[");
		for (int i = 0; i < Math.min(length, ELEMENT_LIMIT); i++) {
			if (i > 0) {
				out.append(", ");
			}
			out.append(McPacketUtil.describe(Array.get(value, i)));
		}
		if (length > ELEMENT_LIMIT) {
			out.append(", ").append(CUT).append(' ').append(length).append(" total");
		}
		return out.append(']').toString();
	}
}
