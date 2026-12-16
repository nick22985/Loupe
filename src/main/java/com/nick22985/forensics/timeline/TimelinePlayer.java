package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditKey;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Timeline;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockData;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.PlayerService;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.platform.WorldService;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelinePlayer implements Timeline {
	public static final List<Double> SPEEDS = List.of(0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0);
	private static final double TICKS_PER_SECOND = 20;
	private static final int EFFECTS_PER_TICK = 3;
	private static final double HALF_WIDTH = 0.3;
	private static final double HEIGHT = 1.8;
	private final ModuleContext ctx;
	private final TimelineSettings settings;
	private final Map<BlockPos, BlockData> originals = new LinkedHashMap<>();
	private final Map<EditKey, Integer> index = new HashMap<>();
	private Session session;
	private String dimension;
	private List<Edit> steps = List.of();
	private int applied;
	private boolean playing;
	private double carry;
	private long revision;

	public TimelinePlayer(ModuleContext ctx, TimelineSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public TimelineSettings settings() {
		return this.settings;
	}

	@Override
	public boolean active() {
		return this.session != null;
	}

	@Override
	public boolean applied(Edit edit) {
		Integer at = this.index.get(edit.key());
		return at != null && at < this.applied;
	}

	@Override
	public long revision() {
		return this.revision;
	}

	public Session session() {
		return this.session;
	}

	public List<Edit> steps() {
		return this.steps;
	}

	public int position() {
		return this.applied;
	}

	public int size() {
		return this.steps.size();
	}

	public Edit current() {
		return this.applied == 0 ? null : this.steps.get(this.applied - 1);
	}

	public List<Edit> recent(int count) {
		int from = Math.max(0, this.applied - count);
		return this.steps.subList(from, this.applied);
	}

	public boolean playing() {
		return this.playing;
	}

	public double speed() {
		return this.settings.speed().get();
	}

	public void speed(double speed) {
		this.settings.speed().set(speed);
		this.revision++;
	}

	public boolean start() {
		Session active = this.ctx.services().get(Sessions.class).active();
		WorldService world = this.ctx.client().world();
		if (active == null || !world.present() || !this.ctx.services().get(ForensicsSettings.class).on()) {
			return false;
		}
		this.stop();
		List<Edit> steps = TimelineUtil.steps(active.visible(), this.settings.items().get());
		if (steps.isEmpty()) {
			return false;
		}
		this.session = active;
		this.dimension = world.dimension();
		this.steps = List.copyOf(steps);
		for (int i = 0; i < this.steps.size(); i++) {
			this.index.putIfAbsent(this.steps.get(i).key(), i);
		}
		this.applied = 0;
		this.playing = false;
		this.carry = 0;
		this.reapply();
		return true;
	}

	public void reapply() {
		Map<BlockPos, String> state = new LinkedHashMap<>();
		for (int i = 0; i < this.steps.size(); i++) {
			Edit edit = this.steps.get(i);
			if (!edit.action().block()) {
				continue;
			}
			if (i < this.applied) {
				state.put(edit.pos(), TimelineUtil.after(edit));
			} else if (!state.containsKey(edit.pos())) {
				state.put(edit.pos(), TimelineUtil.before(edit));
			}
		}
		for (Map.Entry<BlockPos, String> entry : state.entrySet()) {
			this.write(entry.getKey(), entry.getValue());
		}
		this.revision++;
	}

	public void stop() {
		if (this.session == null) {
			return;
		}
		this.restore();
		this.discard();
	}

	public void restore() {
		WorldService world = this.ctx.client().world();
		if (world.present() && Objects.equals(world.dimension(), this.dimension)) {
			for (Map.Entry<BlockPos, BlockData> entry : this.originals.entrySet()) {
				world.setClientBlock(entry.getKey(), entry.getValue());
			}
		}
		this.originals.clear();
		this.revision++;
	}

	public void discard() {
		this.originals.clear();
		this.index.clear();
		this.session = null;
		this.dimension = null;
		this.steps = List.of();
		this.applied = 0;
		this.playing = false;
		this.carry = 0;
		this.revision++;
	}

	public void play() {
		if (this.session == null && !this.start()) {
			return;
		}
		if (this.applied >= this.steps.size()) {
			this.seek(0);
		}
		this.playing = true;
		this.carry = 0;
		this.revision++;
	}

	public void pause() {
		if (this.playing) {
			this.playing = false;
			this.revision++;
		}
	}

	public void toggle() {
		if (this.playing) {
			this.pause();
		} else {
			this.play();
		}
	}

	public void step(int count) {
		this.seek(this.applied + count, Math.abs(count) <= EFFECTS_PER_TICK);
	}

	public void seek(int target) {
		this.seek(target, false);
	}

	private void seek(int target, boolean effects) {
		if (this.session == null) {
			return;
		}
		int goal = TimelineUtil.clamp(target, this.steps.size());
		if (goal == this.applied) {
			return;
		}
		boolean show = effects && this.settings.effects();
		while (this.applied < goal) {
			Edit edit = this.steps.get(this.applied++);
			this.apply(edit, TimelineUtil.after(edit), show);
		}
		while (this.applied > goal) {
			Edit edit = this.steps.get(--this.applied);
			this.apply(edit, TimelineUtil.before(edit), false);
		}
		if (this.applied >= this.steps.size()) {
			this.playing = false;
		}
		this.revision++;
	}

	public void tick() {
		if (this.session == null) {
			return;
		}
		WorldService world = this.ctx.client().world();
		if (!world.present() || !Objects.equals(world.dimension(), this.dimension)) {
			this.discard();
			return;
		}
		if (this.ctx.services().get(Sessions.class).active() != this.session) {
			this.stop();
			return;
		}
		if (!this.playing) {
			return;
		}
		this.carry += this.speed() / TICKS_PER_SECOND;
		int count = (int) this.carry;
		if (count > 0) {
			this.carry -= count;
			this.seek(this.applied + count, count <= EFFECTS_PER_TICK);
		}
	}

	public int indexAt(Instant time) {
		int low = 0;
		int high = this.steps.size();
		while (low < high) {
			int mid = low + high >>> 1;
			if (!this.steps.get(mid).time().isAfter(time)) {
				low = mid + 1;
			} else {
				high = mid;
			}
		}
		return low;
	}

	public List<Edit> preview() {
		Session active = this.ctx.services().get(Sessions.class).active();
		return active == null ? List.of() : TimelineUtil.steps(active.visible(), this.settings.items().get());
	}

	private void apply(Edit edit, String block, boolean effects) {
		if (block == null) {
			return;
		}
		this.write(edit.pos(), block);
		if (effects) {
			String shown = TimelineUtil.placed(edit) ? block : edit.block().id();
			this.ctx.client().world().blockEffect(edit.pos(), shown, TimelineUtil.placed(edit));
		}
	}

	private void write(BlockPos pos, String block) {
		if (block == null || !this.settings.blocks().get() || !block.equals(TimelineUtil.AIR) && this.occupied(pos)) {
			return;
		}
		WorldService world = this.ctx.client().world();
		BlockData before = this.originals.containsKey(pos) ? null : world.clientBlock(pos);
		if (world.setClientBlock(pos, new BlockData(block, Map.of(), null)) && before != null) {
			this.originals.put(pos, before);
		}
	}

	private boolean occupied(BlockPos pos) {
		PlayerService player = this.ctx.client().player();
		if (!player.present()) {
			return false;
		}
		Position at = player.position();
		return pos.x() >= Math.floor(at.x() - HALF_WIDTH) && pos.x() <= Math.floor(at.x() + HALF_WIDTH)
				&& pos.z() >= Math.floor(at.z() - HALF_WIDTH) && pos.z() <= Math.floor(at.z() + HALF_WIDTH)
				&& pos.y() >= Math.floor(at.y()) && pos.y() <= Math.floor(at.y() + HEIGHT);
	}
}
