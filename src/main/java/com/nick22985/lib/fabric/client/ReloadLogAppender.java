package com.nick22985.lib.fabric.client;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Property;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadLogAppender extends AbstractAppender {
	private final ReloadTracker tracker;

	public ReloadLogAppender(ReloadTracker tracker) {
		super("LoupeReloadLog", null, null, true, Property.EMPTY_ARRAY);
		this.tracker = tracker;
	}

	public void install() {
		if (!(LogManager.getContext(false) instanceof LoggerContext context)) {
			return;
		}
		this.start();
		Configuration config = context.getConfiguration();
		config.addAppender(this);
		config.getRootLogger().addAppender(this, Level.WARN, null);
		context.updateLoggers();
	}

	@Override
	public void append(LogEvent event) {
		if (!event.getLevel().isMoreSpecificThan(Level.WARN) || !this.tracker.active()) {
			return;
		}
		String text = event.getMessage() == null ? "" : event.getMessage().getFormattedMessage();
		Throwable thrown = event.getThrown();
		if (thrown != null) {
			text = text + ": " + thrown;
		}
		this.tracker.message(event.getLevel().name(), String.valueOf(event.getLoggerName()), text);
	}
}
