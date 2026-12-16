package com.nick22985.forensics.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Sessions {
	public static final String SINGLEPLAYER = "singleplayer";

	private final Map<SessionKey, Session> sessions = new LinkedHashMap<>();
	private final Map<String, Set<String>> seen = new HashMap<>();
	private final ItemList list;
	private WorldMap worlds = WorldMap.defaults();
	private String server;
	private String dimension;

	public Sessions() {
		this(new ItemList());
	}

	public Sessions(ItemList list) {
		this.list = list;
	}

	public ItemList itemList() {
		return this.list;
	}

	public void server(String server) {
		this.server = server;
	}

	public String server() {
		return this.server;
	}

	public void dimension(String dimension) {
		this.dimension = dimension;
		if (this.server != null && dimension != null) {
			this.seen.computeIfAbsent(this.server, key -> new HashSet<>()).add(dimension);
		}
	}

	public String dimension() {
		return this.dimension;
	}

	public void worlds(WorldMap worlds) {
		this.worlds = worlds;
	}

	public WorldMap worlds() {
		return this.worlds;
	}

	public Session active() {
		if (this.server == null || this.dimension == null) {
			return null;
		}
		return this.session(new SessionKey(this.server, this.dimension));
	}

	public Session session(SessionKey key) {
		return this.sessions.computeIfAbsent(key, created -> new Session(created, this.list));
	}

	public Session find(SessionKey key) {
		return this.sessions.get(key);
	}

	public Session sessionFor(String server, String world) {
		return this.session(new SessionKey(server, this.dimensionOf(server, world)));
	}

	public String dimensionOf(String server, String world) {
		if (world != null && !world.isEmpty() && world.indexOf(':') < 0) {
			String named = WorldMap.NAMESPACE + world.toLowerCase(Locale.ROOT);
			Set<String> known = this.seen.get(server);
			if (known != null && known.contains(named)) {
				return named;
			}
		}
		return this.worlds.dimension(world);
	}

	public boolean add(Edit edit) {
		return this.server != null && this.sessionFor(this.server, edit.world()).store().add(edit);
	}

	public int addAll(String server, Collection<Edit> edits) {
		int added = 0;
		for (Edit edit : edits) {
			if (this.sessionFor(server, edit.world()).store().add(edit)) {
				added++;
			}
		}
		return added;
	}

	public void annotate(String server, Annotation annotation) {
		this.sessionFor(server, annotation.world()).annotations().add(annotation);
	}

	public List<Session> sessionsOf(String server) {
		List<Session> out = new ArrayList<>();
		for (Session session : this.sessions.values()) {
			if (session.key().server().equals(server) && (session.store().size() > 0 || session.annotations().size() > 0)) {
				out.add(session);
			}
		}
		return out;
	}

	public void clear(String server) {
		this.sessions.keySet().removeIf(key -> key.server().equals(server));
	}

	public Collection<Session> all() {
		return Collections.unmodifiableCollection(this.sessions.values());
	}
}
