package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderUtilTest {
	private static Edit edit(long second, int x) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "Steve", Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos(x, 0, 0), "world", "test", null);
	}

	@Test
	void culledEditsAreNearestThenTimeOrdered() {
		List<Edit> edits = List.of(edit(5, 1), edit(1, 50), edit(3, 2), edit(2, 3), edit(4, 300));
		List<Edit> out = RenderUtil.cull(edits, new Position(0, 0, 0), 100, 2, edit -> true);
		assertEquals(List.of(edit(3, 2), edit(5, 1)), out);
		assertEquals(4, RenderUtil.cull(edits, new Position(0, 0, 0), 100, 10, edit -> true).size());
		assertEquals(1, RenderUtil.cull(edits, new Position(0, 0, 0), 100, 10, edit -> edit.pos().x() == 50).size());
	}

	@Test
	void chunksRoundDown() {
		assertEquals(0, RenderUtil.chunk(15.9));
		assertEquals(-1, RenderUtil.chunk(-0.1));
		assertEquals(16, RenderUtil.chunkRadius(256));
		assertEquals(2, RenderUtil.chunkRadius(17));
	}

	@Test
	void pathSkipsShortHops() {
		List<Position> points = List.of(new Position(0, 0, 0), new Position(1, 0, 0), new Position(5, 0, 0), new Position(5, 0, 0), new Position(5, 0, 10));
		List<Segment> path = RenderUtil.path(points, 4);
		assertEquals(List.of(new Segment(new Position(0, 0, 0), new Position(5, 0, 0)), new Segment(new Position(5, 0, 0), new Position(5, 0, 10))), path);
		assertEquals(3, RenderUtil.path(points, 0).size());
		assertTrue(RenderUtil.path(List.of(), 1).isEmpty());
	}

	@Test
	void arrowPointsAlongSegment() {
		List<Position> arrow = RenderUtil.arrow(new Segment(new Position(0, 0, 0), new Position(4, 0, 0)), 1);
		assertEquals(new Position(2.5, 0, 0), arrow.get(0));
		assertEquals(1.5, arrow.get(1).x(), 1.0E-9);
		assertEquals(0.5, Math.abs(arrow.get(1).z()), 1.0E-9);
		assertEquals(-arrow.get(1).z(), arrow.get(2).z(), 1.0E-9);
		List<Position> vertical = RenderUtil.arrow(new Segment(new Position(0, 0, 0), new Position(0, 4, 0)), 1);
		assertEquals(new Position(0, 2.5, 0), vertical.get(0));
		assertEquals(0.5, Math.abs(vertical.get(1).x()), 1.0E-9);
		assertTrue(RenderUtil.arrow(new Segment(new Position(1, 1, 1), new Position(1, 1, 1)), 1).isEmpty());
	}
}
