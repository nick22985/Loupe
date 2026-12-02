package com.nick22985.lib.hook;

import com.nick22985.lib.platform.PlayerInfo;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ChatReceiveEvent extends CancellableEvent {
	private final Text original;
	private final ChatKind kind;
	private final PlayerInfo sender;
	private Text message;

	public ChatReceiveEvent(Text message, ChatKind kind, PlayerInfo sender) {
		this.original = message;
		this.message = message;
		this.kind = kind;
		this.sender = sender;
	}

	public Text original() {
		return this.original;
	}

	public Text message() {
		return this.message;
	}

	public ChatKind kind() {
		return this.kind;
	}

	public PlayerInfo sender() {
		return this.sender;
	}

	public boolean overlay() {
		return this.kind == ChatKind.OVERLAY;
	}

	public void replace(Text message) {
		this.message = message;
	}

	public boolean replaced() {
		return this.message != this.original;
	}
}
