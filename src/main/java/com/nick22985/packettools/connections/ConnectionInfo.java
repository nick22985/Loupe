package com.nick22985.packettools.connections;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionInfo {
	private final int id;
	private final long opened;
	private String origin;
	private String address;
	private boolean login;
	private boolean closed;

	public ConnectionInfo(int id, long opened, String origin) {
		this.id = id;
		this.opened = opened;
		this.origin = origin;
	}

	public int id() {
		return this.id;
	}

	public long opened() {
		return this.opened;
	}

	public String origin() {
		return this.origin;
	}

	public void origin(String origin) {
		this.origin = origin;
	}

	public String address() {
		return this.address;
	}

	public void address(String address) {
		this.address = address;
	}

	public boolean login() {
		return this.login;
	}

	public void login(boolean login) {
		this.login = login;
	}

	public boolean closed() {
		return this.closed;
	}

	public void closed(boolean closed) {
		this.closed = closed;
	}
}
