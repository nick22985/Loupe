package com.nick22985.forensics.api;

import com.nick22985.lib.platform.Position;
import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Deposit(OreKind kind, List<Edit> edits, Instant first, Instant last, List<String> players, Position label, int number) {
	public int size() {
		return this.edits.size();
	}

	public Edit firstEdit() {
		return this.edits.get(0);
	}

	public boolean minedBy(String player) {
		for (String name : this.players) {
			if (name.equalsIgnoreCase(player)) {
				return true;
			}
		}
		return false;
	}

	public Deposit numbered(int number) {
		return new Deposit(this.kind, this.edits, this.first, this.last, this.players, this.label, number);
	}
}
