package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.text.Text;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class UndoTest {
	private static Edit edit(long second, String player) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos((int) second, 0, 0), "world", "test", null);
	}

	private static Session session() {
		Session session = new Session(new SessionKey("server", "world"));
		session.store().add(edit(1, "Steve"));
		session.store().add(edit(2, "Steve"));
		session.store().add(edit(3, "Alex"));
		session.annotations().add(new Annotation(new BlockPos(0, 0, 0), "world", Instant.EPOCH, "one"));
		session.annotations().add(new Annotation(new BlockPos(1, 0, 0), "world", Instant.EPOCH, "two"));
		return session;
	}

	@Test
	void removedPlayerComesBack() {
		Session session = session();
		Undo undo = new Undo();
		assertEquals(2, undo.removePlayer(session, "Steve", Text.literal("remove Steve")));
		assertEquals(1, session.store().size());
		assertEquals("remove Steve", undo.undo().plain());
		assertEquals(3, session.store().size());
		assertNull(undo.undo());
	}

	@Test
	void clearRestoresEditsAndNotes() {
		Session session = session();
		Undo undo = new Undo();
		undo.clear(session, Text.literal("clear"));
		assertEquals(0, session.store().size());
		assertEquals(0, session.annotations().size());
		undo.undo();
		assertEquals(3, session.store().size());
		assertEquals(2, session.annotations().size());
	}

	@Test
	void hideAndNotes() {
		Session session = session();
		Undo undo = new Undo();
		assertTrue(undo.hide(session, "Alex", Text.literal("hide")));
		assertTrue(session.filter().hidden("Alex"));
		assertTrue(undo.removeNote(session, 0, Text.literal("note")));
		assertEquals("two", session.annotations().list().get(0).text());
		undo.undo();
		assertEquals("one", session.annotations().list().get(0).text());
		undo.undo();
		assertFalse(session.filter().hidden("Alex"));
	}

	@Test
	void keepsOnlyTheLatestSteps() {
		Undo undo = new Undo();
		for (int i = 0; i < Undo.LIMIT + 5; i++) {
			undo.push(Text.literal("step " + i), () -> {
			});
		}
		assertEquals(Undo.LIMIT, undo.size());
	}
}
