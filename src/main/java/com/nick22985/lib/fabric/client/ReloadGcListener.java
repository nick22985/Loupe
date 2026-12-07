package com.nick22985.lib.fabric.client;

import com.nick22985.lib.util.GcUtil;
import com.sun.management.GarbageCollectionNotificationInfo;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.openmbean.CompositeData;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadGcListener implements NotificationListener {
	private final ReloadTracker tracker;
	private final long jvmStart;

	public ReloadGcListener(ReloadTracker tracker) {
		this.tracker = tracker;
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
		this.tracker.pause(this.jvmStart + info.getGcInfo().getStartTime(), info.getGcInfo().getDuration(), info.getGcName(), info.getGcCause());
	}
}
