package com.nick22985.lib.util;

import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandExecutor;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.command.HelpTopic;
import com.nick22985.lib.data.Feature;
import com.nick22985.lib.data.GameVersion;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.module.RegistryEntry;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.lib.nbt.SnbtDialect;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.platform.Hand;
import com.nick22985.lib.platform.PlayerService;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class CommandUtil {
	private static final int USAGE_DEPTH = 4;
	private static final int OPEN_DELAY = 1;
	private static final String RELATIVE = "~";

	private CommandUtil() {
	}

	public static CommandContribution contribute(ModuleContext ctx, String group, CommandNode node) {
		return contribute(ctx, group, node, null);
	}

	public static CommandContribution contribute(ModuleContext ctx, String group, CommandNode node, String alias) {
		return contribute(ctx, group, node, alias, ctx.tr("command." + node.name()));
	}

	public static CommandContribution contribute(ModuleContext ctx, String group, CommandNode node, String alias, Text description) {
		CommandContribution contribution = new CommandContribution(group, node, description, alias);
		return ctx.register(CommandContribution.REGISTRY, contribution.id(), contribution);
	}

	public static List<CommandContribution> contributions(ModuleContext ctx) {
		return owned(ctx, ctx.registry(CommandContribution.REGISTRY).entries());
	}

	public static List<HelpTopic> helpTopics(ModuleContext ctx) {
		return owned(ctx, ctx.registry(HelpTopic.REGISTRY).entries());
	}

	private static <T> List<T> owned(ModuleContext ctx, List<RegistryEntry<T>> entries) {
		List<T> out = new ArrayList<>();
		for (RegistryEntry<T> entry : entries) {
			if (ctx.namespace().equals(ctx.kernel().namespace(entry.owner()))) {
				out.add(entry.value());
			}
		}
		return out;
	}

	public static HelpTopic helpTopic(ModuleContext ctx, String group, String name, Supplier<List<Text>> lines) {
		HelpTopic topic = new HelpTopic(group, name, ctx.tr("help." + name), lines);
		return ctx.register(HelpTopic.REGISTRY, topic.id(), topic);
	}

	public static String usage(CommandNode node) {
		return label(node) + suffix(node, 0);
	}

	public static String label(CommandNode node) {
		return node.isLiteral() ? node.name() : "<" + node.name() + ">";
	}

	private static String suffix(CommandNode node, int depth) {
		List<CommandNode> children = node.children();
		if (children.isEmpty() || depth >= USAGE_DEPTH) {
			return "";
		}
		String inner;
		if (children.size() == 1) {
			inner = label(children.get(0)) + suffix(children.get(0), depth + 1);
		} else {
			List<String> labels = new ArrayList<>();
			for (CommandNode child : children) {
				labels.add(label(child));
			}
			inner = String.join("|", labels);
		}
		if (node.executor() != null) {
			return " [" + inner + "]";
		}
		return children.size() == 1 ? " " + inner : " (" + inner + ")";
	}

	public static CommandNode coordinates(CommandExecutor executor, CommandNode... next) {
		CommandNode z = CommandNode.argument("z", ArgSpec.word().suggest(() -> List.of(RELATIVE)));
		if (executor != null) {
			z.executes(executor);
		}
		for (CommandNode child : next) {
			z.then(child);
		}
		return CommandNode.argument("x", ArgSpec.word().suggest(() -> List.of(RELATIVE))).then(CommandNode.argument("y", ArgSpec.word().suggest(() -> List.of(RELATIVE))).then(z));
	}

	public static Position position(ModuleContext ctx, CommandContext context) throws CommandException {
		Position base = ctx.client().player().position();
		return new Position(coordinate(context, "x", base.x()), coordinate(context, "y", base.y()), coordinate(context, "z", base.z()));
	}

	private static double coordinate(CommandContext context, String name, double base) throws CommandException {
		String value = context.string(name);
		try {
			if (value.startsWith(RELATIVE)) {
				return value.length() == 1 ? base : base + Double.parseDouble(value.substring(1));
			}
			return Double.parseDouble(value);
		} catch (NumberFormatException e) {
			throw new CommandException(error("bad_coordinate", value));
		}
	}

	public static Text error(String key, Object... args) {
		return Text.translatable("nick22985lib.command." + key, args);
	}

	public static GameVersion version(ModuleContext ctx) {
		return ctx.platform().game().version();
	}

	public static SnbtDialect dialect(GameVersion version) {
		return Feature.MODERN_SNBT.in(version) ? SnbtDialect.MODERN : SnbtDialect.LEGACY;
	}

	public static <T> T service(ModuleContext ctx, Class<T> type) throws CommandException {
		Optional<T> found = ctx.services().find(type);
		if (found.isEmpty()) {
			throw new CommandException(error("unavailable"));
		}
		return found.get();
	}

	public static void later(ModuleContext ctx, Runnable task) {
		ctx.platform().scheduler().later(OPEN_DELAY, task);
	}

	public static GameItem heldItem(ModuleContext ctx) throws CommandException {
		GameItem item = ctx.client().player().held(Hand.MAIN);
		if (!InventoryUtil.present(item)) {
			throw new CommandException(error("no_item"));
		}
		return item;
	}

	public static void give(ModuleContext ctx, CommandContext command, CompoundTag tag, Text done) throws CommandException {
		if (!ctx.client().player().creative()) {
			throw new CommandException(error("creative"));
		}
		GameItem item = ctx.client().items().fromTag(tag);
		if (!InventoryUtil.present(item)) {
			throw new CommandException(error("invalid_item"));
		}
		if (!ctx.client().player().give(item)) {
			throw new CommandException(error("inventory_full"));
		}
		if (done != null) {
			command.feedback(done);
		}
	}
}
