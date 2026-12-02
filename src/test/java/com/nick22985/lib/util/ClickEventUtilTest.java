package com.nick22985.lib.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TranslatableContent;
import org.junit.jupiter.api.Test;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
class ClickEventUtilTest {
	@Test
	void urlsNeedHttpScheme() {
		assertTrue(ClickEventUtil.validValue(ClickAction.OPEN_URL, "https://example.com/a?b=c"));
		assertTrue(ClickEventUtil.validValue(ClickAction.OPEN_URL, "HTTP://example.com"));
		assertFalse(ClickEventUtil.validValue(ClickAction.OPEN_URL, "example.com"));
		assertFalse(ClickEventUtil.validValue(ClickAction.OPEN_URL, "file:///etc/passwd"));
		assertFalse(ClickEventUtil.validValue(ClickAction.OPEN_URL, "https://exa mple.com"));
	}

	@Test
	void pagesArePositive() {
		assertTrue(ClickEventUtil.validValue(ClickAction.CHANGE_PAGE, "3"));
		assertFalse(ClickEventUtil.validValue(ClickAction.CHANGE_PAGE, "0"));
		assertFalse(ClickEventUtil.validValue(ClickAction.CHANGE_PAGE, "two"));
	}

	@Test
	void otherActionsAndEmptyPass() {
		assertTrue(ClickEventUtil.validValue(ClickAction.RUN_COMMAND, "anything"));
		assertTrue(ClickEventUtil.validValue(ClickAction.OPEN_URL, ""));
	}

	@Test
	void marksFileClicksInArgsAndSiblings() {
		Text link = Text.literal("shot.png", Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.OPEN_FILE, "a/shot.png")));
		Text text = Text.translatable("saved", link).append(Text.literal("!", Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.OPEN_FILE, "b.png"))));
		assertTrue(ClickEventUtil.hasFileClick(text));
		Text marked = ClickEventUtil.markFileClicks(text);
		assertFalse(ClickEventUtil.hasFileClick(marked));
		Text arg = (Text) ((TranslatableContent) marked.content()).args().get(0);
		assertEquals(ClickAction.COPY_TO_CLIPBOARD, arg.style().clickEvent().action());
		assertEquals("a/shot.png", ClickEventUtil.markedFile(arg.style().clickEvent().value()));
		assertEquals("b.png", ClickEventUtil.markedFile(marked.siblings().get(0).style().clickEvent().value()));
		assertNull(ClickEventUtil.markedFile("plain copy"));
		assertFalse(ClickEventUtil.hasFileClick(Text.literal("none")));
	}
}
