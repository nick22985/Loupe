package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.ChunkUtil;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditStore {
	private final List<Edit> edits = new ArrayList<>();
	private final Map<Long, List<Edit>> chunks = new HashMap<>();
	private final Map<String, List<Edit>> players = new LinkedHashMap<>();
	private final Map<String, String> names = new HashMap<>();
	private final Set<EditKey> keys = new HashSet<>();
	private final Map<EditKey, Long> batches = new HashMap<>();
	private final Set<EditKey> claimed = new HashSet<>();
	private long batch;
	private long revision;

	public boolean add(Edit edit, long batch, Instant now) {
		int before = this.edits.size();
		this.merge(edit, batch, now);
		return this.edits.size() > before;
	}

	public Edit merge(Edit edit, long batch, Instant now) {
		if (edit.precision() != TimePrecision.RELATIVE) {
			this.add(edit);
			return this.stored(edit.key());
		}
		if (batch != this.batch) {
			this.batch = batch;
			this.claimed.clear();
		}
		Edit logged = this.logged(edit, batch, now);
		if (logged != null) {
			this.claimed.add(logged.key());
			this.upgrade(logged, edit.item());
			return this.stored(logged.key());
		}
		if (this.add(edit)) {
			this.batches.put(edit.key(), batch);
		}
		return this.stored(edit.key());
	}

	private Edit stored(EditKey key) {
		for (Edit other : this.at(key.pos())) {
			if (other.key().equals(key)) {
				return other;
			}
		}
		return null;
	}

	private Edit logged(Edit edit, long batch, Instant now) {
		EditKey key = edit.key();
		Edit best = null;
		Duration closest = null;
		for (Edit other : this.at(edit.pos())) {
			EditKey otherKey = other.key();
			if (other.precision() != TimePrecision.RELATIVE || !key.sameChange(otherKey) || !this.sameItem(edit, other) || this.claimed.contains(otherKey) || Objects.equals(this.batches.get(otherKey), batch)) {
				continue;
			}
			Duration gap = Duration.between(other.time(), edit.time()).abs();
			if (gap.compareTo(TimeUtil.relativeTolerance(other.time(), now)) <= 0 && (closest == null || gap.compareTo(closest) < 0)) {
				best = other;
				closest = gap;
			}
		}
		return best;
	}

	public boolean add(Edit edit) {
		if (!this.keys.add(edit.key())) {
			if (edit.item() != null) {
				for (Edit other : this.at(edit.pos())) {
					if (other.key().equals(edit.key())) {
						this.upgrade(other, edit.item());
					}
				}
			}
			return false;
		}
		this.insert(this.edits, edit);
		this.chunks.computeIfAbsent(edit.chunk(), key -> new ArrayList<>()).add(edit);
		String player = this.playerKey(edit.player());
		this.names.putIfAbsent(player, edit.player());
		this.insert(this.players.computeIfAbsent(player, key -> new ArrayList<>()), edit);
		this.revision++;
		return true;
	}

	public int addAll(Collection<Edit> edits) {
		int added = 0;
		for (Edit edit : edits) {
			if (this.add(edit)) {
				added++;
			}
		}
		return added;
	}

	public int removePlayer(String player) {
		List<Edit> removed = this.players.remove(this.playerKey(player));
		if (removed == null || removed.isEmpty()) {
			return 0;
		}
		this.names.remove(this.playerKey(player));
		Set<Edit> gone = new HashSet<>(removed);
		this.edits.removeIf(gone::contains);
		for (Edit edit : removed) {
			this.keys.remove(edit.key());
			this.batches.remove(edit.key());
			List<Edit> chunk = this.chunks.get(edit.chunk());
			if (chunk != null) {
				chunk.removeIf(gone::contains);
				if (chunk.isEmpty()) {
					this.chunks.remove(edit.chunk());
				}
			}
		}
		this.revision++;
		return removed.size();
	}

	public boolean remove(Edit edit) {
		if (!this.keys.remove(edit.key())) {
			return false;
		}
		this.batches.remove(edit.key());
		this.edits.remove(edit);
		List<Edit> chunk = this.chunks.get(edit.chunk());
		if (chunk != null) {
			chunk.remove(edit);
			if (chunk.isEmpty()) {
				this.chunks.remove(edit.chunk());
			}
		}
		String player = this.playerKey(edit.player());
		List<Edit> owned = this.players.get(player);
		if (owned != null) {
			owned.remove(edit);
			if (owned.isEmpty()) {
				this.players.remove(player);
				this.names.remove(player);
			}
		}
		this.revision++;
		return true;
	}

	public void clear() {
		if (this.edits.isEmpty()) {
			return;
		}
		this.edits.clear();
		this.chunks.clear();
		this.players.clear();
		this.names.clear();
		this.keys.clear();
		this.batches.clear();
		this.claimed.clear();
		this.revision++;
	}

	public List<Edit> edits() {
		return Collections.unmodifiableList(this.edits);
	}

	public List<Edit> chunk(int chunkX, int chunkZ) {
		List<Edit> chunk = this.chunks.get(ChunkUtil.key(chunkX, chunkZ));
		return chunk == null ? List.of() : Collections.unmodifiableList(chunk);
	}

	public List<Edit> around(int chunkX, int chunkZ, int radius) {
		List<Edit> out = new ArrayList<>();
		long side = radius * 2L + 1;
		if (side * side > this.chunks.size()) {
			for (Map.Entry<Long, List<Edit>> entry : this.chunks.entrySet()) {
				int x = (int) (entry.getKey() >> 32);
				int z = (int) (long) entry.getKey();
				if (Math.abs(x - chunkX) <= radius && Math.abs(z - chunkZ) <= radius) {
					out.addAll(entry.getValue());
				}
			}
			return out;
		}
		for (int x = chunkX - radius; x <= chunkX + radius; x++) {
			for (int z = chunkZ - radius; z <= chunkZ + radius; z++) {
				List<Edit> chunk = this.chunks.get(ChunkUtil.key(x, z));
				if (chunk != null) {
					out.addAll(chunk);
				}
			}
		}
		return out;
	}

	public List<Edit> at(BlockPos pos) {
		List<Edit> out = new ArrayList<>();
		for (Edit edit : this.chunk(pos.x() >> 4, pos.z() >> 4)) {
			if (edit.pos().equals(pos)) {
				out.add(edit);
			}
		}
		return out;
	}

	public List<Edit> player(String player) {
		List<Edit> edits = this.players.get(this.playerKey(player));
		return edits == null ? List.of() : Collections.unmodifiableList(edits);
	}

	public Map<String, Integer> players() {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (Map.Entry<String, List<Edit>> entry : this.players.entrySet()) {
			out.put(this.names.get(entry.getKey()), entry.getValue().size());
		}
		return out;
	}

	public Edit previous(Edit edit) {
		return this.step(edit, -1);
	}

	public Edit next(Edit edit) {
		return this.step(edit, 1);
	}

	public boolean contains(Edit edit) {
		return this.keys.contains(edit.key());
	}

	public int size() {
		return this.edits.size();
	}

	public long revision() {
		return this.revision;
	}

	private Edit step(Edit edit, int direction) {
		List<Edit> edits = this.players.get(this.playerKey(edit.player()));
		if (edits == null) {
			return null;
		}
		int index = edits.indexOf(edit);
		if (index < 0) {
			return null;
		}
		int target = index + direction;
		return target < 0 || target >= edits.size() ? null : edits.get(target);
	}

	private boolean sameItem(Edit edit, Edit other) {
		return edit.item() == null || other.item() == null || ItemUtil.same(edit.item(), other.item());
	}

	private void upgrade(Edit edit, EditItem item) {
		if (item == null || edit.item() != null) {
			return;
		}
		Edit upgraded = edit.withItem(item);
		this.replace(this.edits, edit, upgraded);
		this.replace(this.chunks.get(edit.chunk()), edit, upgraded);
		this.replace(this.players.get(this.playerKey(edit.player())), edit, upgraded);
		this.revision++;
	}

	private void replace(List<Edit> list, Edit edit, Edit upgraded) {
		int index = list == null ? -1 : list.indexOf(edit);
		if (index >= 0) {
			list.set(index, upgraded);
		}
	}

	private void insert(List<Edit> list, Edit edit) {
		int low = 0;
		int high = list.size();
		while (low < high) {
			int mid = low + high >>> 1;
			if (list.get(mid).time().compareTo(edit.time()) <= 0) {
				low = mid + 1;
			} else {
				high = mid;
			}
		}
		list.add(low, edit);
	}

	private String playerKey(String player) {
		return player.toLowerCase(Locale.ROOT);
	}
}
