package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TeleporterTest {
	@Test
	void usesTpposWhenTheServerHasIt() {
		Teleporter teleporter = new Teleporter(() -> "auto", root -> root.equals("tppos"), command -> {
		});
		assertEquals("/tppos 10.5 64 -4.5", teleporter.command(new BlockPos(10, 64, -5), "world"));
	}

	@Test
	void fallsBackToTp() {
		Teleporter teleporter = new Teleporter(() -> null, root -> false, command -> {
		});
		assertEquals("/tp 0.5 5 0.5", teleporter.command(new BlockPos(0, 5, 0), "world"));
	}

	@Test
	void fillsCustomTemplates() {
		List<String> sent = new ArrayList<>();
		Teleporter teleporter = new Teleporter(() -> "mv tp {world} {bx} {by} {bz}", root -> false, sent::add);
		teleporter.teleport(new BlockPos(1, 2, 3), "world_nether");
		assertEquals(List.of("/mv tp world_nether 1 2 3"), sent);
	}
}
