package com.nick22985.lib.util;

import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Content;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TranslatableContent;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ClickEventUtil {
	public static final String FILE_MARKER = "nick22985:open_file:";

	private ClickEventUtil() {
	}

	public static boolean hasFileClick(Text text) {
		ClickEvent click = text.style().clickEvent();
		if (click != null && click.action() == ClickAction.OPEN_FILE) {
			return true;
		}
		if (text.content() instanceof TranslatableContent translatable) {
			for (Object arg : translatable.args()) {
				if (arg instanceof Text argText && hasFileClick(argText)) {
					return true;
				}
			}
		}
		for (Text sibling : text.siblings()) {
			if (hasFileClick(sibling)) {
				return true;
			}
		}
		return false;
	}

	public static Text markFileClicks(Text text) {
		Text out = text;
		ClickEvent click = text.style().clickEvent();
		if (click != null && click.action() == ClickAction.OPEN_FILE) {
			out = out.withStyle(text.style().withClickEvent(new ClickEvent(ClickAction.COPY_TO_CLIPBOARD, FILE_MARKER + click.value())));
		}
		Content content = text.content();
		if (content instanceof TranslatableContent translatable) {
			List<Object> args = new ArrayList<>(translatable.args().size());
			for (Object arg : translatable.args()) {
				args.add(arg instanceof Text argText ? markFileClicks(argText) : arg);
			}
			out = out.withContent(new TranslatableContent(translatable.key(), translatable.fallback(), args));
		}
		List<Text> siblings = new ArrayList<>(text.siblings().size());
		for (Text sibling : text.siblings()) {
			siblings.add(markFileClicks(sibling));
		}
		return out.withSiblings(siblings);
	}

	public static String markedFile(String clipboard) {
		return clipboard != null && clipboard.startsWith(FILE_MARKER) ? clipboard.substring(FILE_MARKER.length()) : null;
	}

	public static boolean validValue(ClickAction action, String value) {
		if (action == null || value == null || value.isEmpty()) {
			return true;
		}
		if (action == ClickAction.OPEN_URL) {
			return validUrl(value);
		}
		if (action == ClickAction.CHANGE_PAGE) {
			return validPage(value);
		}
		return true;
	}

	public static boolean validUrl(String value) {
		try {
			URI uri = new URI(value);
			String scheme = uri.getScheme();
			return scheme != null && (scheme.toLowerCase(Locale.ROOT).equals("http") || scheme.toLowerCase(Locale.ROOT).equals("https")) && uri.getHost() != null;
		} catch (URISyntaxException e) {
			return false;
		}
	}

	public static boolean validPage(String value) {
		try {
			return Integer.parseInt(value.trim()) > 0;
		} catch (NumberFormatException e) {
			return false;
		}
	}
}
