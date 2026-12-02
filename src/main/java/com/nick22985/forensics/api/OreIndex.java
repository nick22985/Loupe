package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.OreUtil;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class OreIndex {
	private final OreKinds kinds;
	private final Supplier<OreOrder> order;
	private Session session;
	private long builtRevision = -1;
	private OreOrder builtOrder;
	private List<Deposit> deposits = List.of();
	private long revision;

	public OreIndex(OreKinds kinds, Supplier<OreOrder> order) {
		this.kinds = kinds;
		this.order = order;
	}

	public OreKinds kinds() {
		return this.kinds;
	}

	public List<Deposit> deposits(Session session) {
		if (session == null) {
			return List.of();
		}
		OreOrder order = this.order.get();
		if (session != this.session || session.store().revision() != this.builtRevision || order != this.builtOrder) {
			this.deposits = OreUtil.number(OreUtil.group(session.store().edits(), this.kinds), order);
			this.session = session;
			this.builtRevision = session.store().revision();
			this.builtOrder = order;
			this.revision++;
		}
		return this.deposits;
	}

	public Deposit depositOf(Session session, Edit edit) {
		for (Deposit deposit : this.deposits(session)) {
			if (deposit.edits().contains(edit)) {
				return deposit;
			}
		}
		return null;
	}

	public long revision() {
		return this.revision;
	}
}
