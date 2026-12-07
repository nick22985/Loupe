package com.nick22985.lib.fabric.net;

import com.nick22985.lib.fabric.util.McPacketUtil;
import com.nick22985.lib.fabric.util.McPayloadUtil;
import com.nick22985.lib.platform.ChannelMessage;
import com.nick22985.lib.platform.PacketBundle;
import com.nick22985.lib.platform.PacketMessage;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketTap {
	private static final int KEEP = 4096;

	private final List<Consumer<ChannelMessage>> watchers = new CopyOnWriteArrayList<>();
	private final List<PacketWatch> packetWatchers = new CopyOnWriteArrayList<>();
	private final ThreadLocal<Integer> start = new ThreadLocal<>();
	private final ThreadLocal<PayloadCapture> captured = new ThreadLocal<>();
	private final AtomicInteger bundles = new AtomicInteger();

	public void watch(Consumer<ChannelMessage> watcher) {
		this.watchers.add(watcher);
	}

	public void watch(PacketWatch watch) {
		this.packetWatchers.add(watch);
	}

	public boolean active() {
		return !this.watchers.isEmpty();
	}

	public void decoding(FriendlyByteBuf buf) {
		if (this.active()) {
			this.start.set(buf.readerIndex());
		}
	}

	public void decoded(FriendlyByteBuf buf, Object payload, boolean withId) {
		Integer from = this.start.get();
		if (from == null) {
			return;
		}
		this.start.remove();
		try {
			FriendlyByteBuf read = new FriendlyByteBuf(buf.slice(from, buf.readerIndex() - from));
			if (withId) {
				read.readUtf();
			}
			int size = read.readableBytes();
			byte[] data = new byte[Math.min(size, KEEP)];
			read.readBytes(data);
			this.captured.set(new PayloadCapture(payload, size, data));
		} catch (RuntimeException e) {
			this.captured.remove();
		}
	}

	public void packet(Packet<?> packet, boolean incoming) {
		List<Packet<?>> parts = McPacketUtil.unbundle(packet);
		if (!this.packetWatchers.isEmpty()) {
			this.log(packet, parts, incoming);
		}
		if (!this.active()) {
			return;
		}
		for (Packet<?> part : parts) {
			this.channel(part, incoming);
		}
	}

	private void channel(Packet<?> packet, boolean incoming) {
		Object payload = McPayloadUtil.payload(packet);
		if (payload == null) {
			return;
		}
		long time = System.currentTimeMillis();
		String channel = McPayloadUtil.channel(payload);
		PayloadCapture capture = incoming ? this.captured.get() : null;
		ChannelMessage message;
		if (capture != null && capture.payload() == payload) {
			this.captured.remove();
			message = new ChannelMessage(time, true, channel, capture.size(), capture.data());
		} else {
			byte[] data = McPayloadUtil.data(packet, payload);
			message = new ChannelMessage(time, incoming, channel, data == null ? -1 : data.length, data == null || data.length <= KEEP ? data : Arrays.copyOf(data, KEEP));
		}
		Minecraft.getInstance().execute(() -> {
			for (Consumer<ChannelMessage> watcher : this.watchers) {
				watcher.accept(message);
			}
		});
	}

	private void log(Packet<?> packet, List<Packet<?>> parts, boolean incoming) {
		long time = System.currentTimeMillis();
		if (!McPacketUtil.bundle(packet)) {
			this.log(packet, time, incoming, null);
			return;
		}
		int id = this.bundles.incrementAndGet();
		this.log(packet, time, incoming, new PacketBundle(id, PacketBundle.HEADER, parts.size()));
		for (int i = 0; i < parts.size(); i++) {
			this.log(parts.get(i), time, incoming, new PacketBundle(id, i, parts.size()));
		}
	}

	private void log(Packet<?> packet, long time, boolean incoming, PacketBundle bundle) {
		String name = McPacketUtil.name(packet);
		PacketMessage brief = new PacketMessage(time, incoming, name, null, bundle);
		PacketMessage detailed = null;
		for (PacketWatch watch : this.packetWatchers) {
			if (!watch.detail().test(name)) {
				watch.watcher().accept(brief);
				continue;
			}
			if (detailed == null) {
				detailed = new PacketMessage(time, incoming, name, McPacketUtil.fields(packet), bundle);
			}
			watch.watcher().accept(detailed);
		}
	}
}
