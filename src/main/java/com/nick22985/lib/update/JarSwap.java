package com.nick22985.lib.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class JarSwap {
	private static final int ATTEMPTS = 100;
	private static final long RETRY_MILLIS = 200;
	private static final long WAIT_MINUTES = 10;

	private JarSwap() {
	}

	public static void main(String[] args) throws Exception {
		Optional<ProcessHandle> game = ProcessHandle.of(Long.parseLong(args[0]));
		if (game.isPresent()) {
			game.get().onExit().get(WAIT_MINUTES, TimeUnit.MINUTES);
		}
		int i = 1;
		while (i + 2 < args.length) {
			Path staged = Path.of(args[i]);
			Path target = Path.of(args[i + 1]);
			int count = Integer.parseInt(args[i + 2]);
			List<Path> old = new ArrayList<>();
			for (int j = 0; j < count; j++) {
				old.add(Path.of(args[i + 3 + j]));
			}
			i += 3 + count;
			System.out.println(swap(old, staged, target) ? "Replaced " + old + " with " + target : "Could not replace " + old);
		}
	}

	private static boolean swap(List<Path> old, Path staged, Path target) throws InterruptedException {
		if (Files.notExists(staged)) {
			return Files.exists(target);
		}
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			try {
				for (Path jar : old) {
					Files.deleteIfExists(jar);
				}
				Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
				return true;
			} catch (IOException e) {
				Thread.sleep(RETRY_MILLIS);
			}
		}
		return false;
	}
}
