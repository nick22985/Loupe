package com.nick22985.lib.fabric.client;

import com.nick22985.lib.util.GcUtil;
import com.sun.management.GarbageCollectionNotificationInfo;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.function.BiConsumer;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.openmbean.CompositeData;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class GcPauseListener implements NotificationListener {
	private final BiConsumer<Long, Long> listener;
	private final long jvmStart;

	public GcPauseListener(BiConsumer<Long, Long> listener) {
		this.listener = listener;
		this.jvmStart = ManagementFactory.getRuntimeMXBean().getStartTime();
	}

	public void install() {
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			if (bean instanceof NotificationEmitter emitter) {
				emitter.addNotificationListener(this, null, null);
			}
		}
	}

	@Override
	public void handleNotification(Notification notification, Object handback) {
		if (!GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(notification.getType()) || !(notification.getUserData() instanceof CompositeData data)) {
			return;
		}
		GarbageCollectionNotificationInfo info = GarbageCollectionNotificationInfo.from(data);
		if (GcUtil.concurrent(info.getGcName())) {
			return;
		}
		this.listener.accept(this.jvmStart + info.getGcInfo().getStartTime(), info.getGcInfo().getDuration());
	}
}
