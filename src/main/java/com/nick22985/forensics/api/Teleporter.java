package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.SourceUtil;
import com.nick22985.lib.platform.BlockPos;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Teleporter {
	public static final String TPPOS = "/tppos {bx} {by} {bz}";
	public static final String TP = "/tp {x} {y} {z}";
	private final Supplier<String> template;
	private final Predicate<String> serverKnows;
	private final Consumer<String> sender;

	public Teleporter(Supplier<String> template, Predicate<String> serverKnows, Consumer<String> sender) {
		this.template = template;
		this.serverKnows = serverKnows;
		this.sender = sender;
	}

	public String command(BlockPos pos, String world) {
		String template = this.template.get();
		if (template == null || template.isBlank() || template.equalsIgnoreCase(ServerProfile.AUTO)) {
			template = this.serverKnows.test("tppos") ? TPPOS : TP;
		}
		Map<String, String> values = new HashMap<>();
		values.put("x", String.format(Locale.ROOT, "%.1f", pos.x() + 0.5));
		values.put("y", Integer.toString(pos.y()));
		values.put("z", String.format(Locale.ROOT, "%.1f", pos.z() + 0.5));
		values.put("bx", Integer.toString(pos.x()));
		values.put("by", Integer.toString(pos.y()));
		values.put("bz", Integer.toString(pos.z()));
		values.put("world", world == null ? "" : world);
		String command = SourceUtil.fill(template.trim(), values);
		return command.startsWith("/") ? command : "/" + command;
	}

	public void teleport(BlockPos pos, String world) {
		this.sender.accept(this.command(pos, world));
	}
}
