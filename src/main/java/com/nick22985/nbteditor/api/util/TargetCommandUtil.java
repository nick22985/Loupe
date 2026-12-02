package com.nick22985.nbteditor.api.util;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.TagMutation;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.platform.Hand;
import com.nick22985.lib.platform.Hit;
import com.nick22985.lib.platform.PlayerService;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.lib.util.ErrorUtil;
import com.nick22985.lib.util.InventoryUtil;
import com.nick22985.lib.util.ItemStackUtil;
import com.nick22985.nbteditor.api.editor.EditorService;
import com.nick22985.nbteditor.api.target.ItemTargets;
import com.nick22985.nbteditor.api.target.Target;
import com.nick22985.nbteditor.api.target.TargetCapability;
import com.nick22985.nbteditor.api.target.WorldTargets;
import java.util.Optional;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TargetCommandUtil {
	private static final double REACH = 16;

	private TargetCommandUtil() {
	}

	public static Target heldTarget(ModuleContext ctx) throws CommandException {
		CommandUtil.heldItem(ctx);
		return CommandUtil.service(ctx, ItemTargets.class).held(Hand.MAIN);
	}

	public static Optional<Target> targeted(ModuleContext ctx) {
		Optional<WorldTargets> world = ctx.services().find(WorldTargets.class);
		if (world.isEmpty()) {
			return Optional.empty();
		}
		Hit hit = ctx.client().world().targeted(REACH, false);
		return hit == null ? Optional.empty() : world.get().hit(hit);
	}

	public static Target heldOrTargeted(ModuleContext ctx) throws CommandException {
		if (InventoryUtil.present(ctx.client().player().held(Hand.MAIN))) {
			return CommandUtil.service(ctx, ItemTargets.class).held(Hand.MAIN);
		}
		Optional<Target> target = targeted(ctx);
		if (target.isPresent()) {
			return target.get();
		}
		throw new CommandException(CommandUtil.error("no_target"));
	}

	public static Target targetedOrHeld(ModuleContext ctx) throws CommandException {
		Optional<Target> target = targeted(ctx);
		if (target.isPresent()) {
			return target.get();
		}
		if (InventoryUtil.present(ctx.client().player().held(Hand.MAIN))) {
			return CommandUtil.service(ctx, ItemTargets.class).held(Hand.MAIN);
		}
		throw new CommandException(CommandUtil.error("no_target"));
	}

	public static Target newHeld(ModuleContext ctx, String id) throws CommandException {
		PlayerService player = ctx.client().player();
		if (!player.creative()) {
			throw new CommandException(CommandUtil.error("creative"));
		}
		if (InventoryUtil.present(player.held(Hand.MAIN))) {
			throw new CommandException(CommandUtil.error("hand_occupied"));
		}
		if (!ctx.client().items().isItem(id)) {
			throw new CommandException(CommandUtil.error("invalid_item"));
		}
		GameItem item = ctx.client().items().fromTag(ItemStackUtil.create(id, 1, CommandUtil.version(ctx)));
		if (!player.setSlot(player.selectedSlot(), item)) {
			throw new CommandException(CommandUtil.error("invalid_item"));
		}
		return CommandUtil.service(ctx, ItemTargets.class).held(Hand.MAIN);
	}

	public static void editHeld(ModuleContext ctx, CommandContext command, TagMutation mutation, Text done) throws CommandException {
		GameItem item = CommandUtil.heldItem(ctx);
		Target target = CommandUtil.service(ctx, ItemTargets.class).held(Hand.MAIN);
		if (!target.can(TargetCapability.WRITE)) {
			throw new CommandException(CommandUtil.error("read_only"));
		}
		CompoundTag tag = item.tag().copy();
		mutation.apply(tag);
		save(ctx, command, target, tag, done);
	}

	public static void save(ModuleContext ctx, CommandContext command, Target target, CompoundTag tag, Text done) {
		target.save(tag).whenComplete((ignored, failure) -> ctx.platform().scheduler().client(() -> {
			if (failure != null) {
				command.error(ErrorUtil.message(failure));
			} else if (done != null) {
				command.feedback(done);
			}
		}));
	}

	public static void openEditor(ModuleContext ctx, Target target, String tab) throws CommandException {
		EditorService editor = CommandUtil.service(ctx, EditorService.class);
		CommandUtil.later(ctx, () -> editor.open(target, tab));
	}
}
