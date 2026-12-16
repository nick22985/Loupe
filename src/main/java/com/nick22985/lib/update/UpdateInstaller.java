package com.nick22985.lib.update;

import com.nick22985.lib.log.Log;
import com.nick22985.lib.util.HexUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class UpdateInstaller {
	private static final String PENDING = "pending.txt";
	private static final String SWAP_LOG = "swap.log";
	private static final String PARKED = ".download";
	private static final String PART = ".part";

	private final Path dir;
	private final AssetDownloader downloader;
	private final Log log;
	private final List<PendingSwap> pending = new ArrayList<>();
	private String version;

	public UpdateInstaller(Path dir, AssetDownloader downloader, Log log) {
		this.dir = dir;
		this.downloader = downloader;
		this.log = log;
	}

	public synchronized void load() {
		Path file = this.dir.resolve(PENDING);
		if (!Files.isRegularFile(file)) {
			return;
		}
		try {
			List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
			for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
				String[] parts = line.split("\t");
				if (parts.length >= 3 && Files.exists(Path.of(parts[1]))) {
					List<Path> old = new ArrayList<>();
					old.add(Path.of(parts[0]));
					for (int i = 3; i < parts.length; i++) {
						old.add(Path.of(parts[i]));
					}
					this.pending.add(new PendingSwap(List.copyOf(old), Path.of(parts[1]), Path.of(parts[2])));
				}
			}
			this.version = this.pending.isEmpty() || lines.isEmpty() ? null : lines.get(0).trim();
			this.save();
		} catch (IOException | RuntimeException e) {
			this.log.warn("Could not read the pending update list: " + e.getMessage());
		}
	}

	public synchronized String pendingVersion() {
		return this.version;
	}

	public void download(UpdatePlan plan, IntConsumer progress) throws IOException, InterruptedException {
		Files.createDirectories(this.dir);
		this.discard();
		List<PendingSwap> staged = new ArrayList<>();
		int done = 0;
		for (UpdateFile file : plan.files()) {
			progress.accept(done);
			Path part = this.dir.resolve(file.asset().name() + PART);
			Path out = this.dir.resolve(file.asset().name());
			try {
				this.downloader.download(file.asset(), part);
				this.verify(file.asset(), part);
				Files.move(part, out, StandardCopyOption.REPLACE_EXISTING);
			} finally {
				Files.deleteIfExists(part);
			}
			staged.add(new PendingSwap(file.old(), out, file.target()));
			done++;
		}
		progress.accept(done);
		synchronized (this) {
			this.pending.clear();
			this.pending.addAll(staged);
			this.version = plan.release().version();
			this.save();
		}
	}

	public synchronized void apply() {
		if (this.pending.isEmpty()) {
			return;
		}
		List<PendingSwap> left = new ArrayList<>();
		for (PendingSwap swap : this.pending) {
			if (!Files.exists(swap.staged())) {
				continue;
			}
			Path parked = swap.target().resolveSibling(swap.target().getFileName() + PARKED);
			try {
				if (!swap.staged().equals(parked)) {
					Files.move(swap.staged(), parked, StandardCopyOption.REPLACE_EXISTING);
				}
			} catch (IOException e) {
				this.log.warn("Could not move " + swap.staged() + " next to " + swap.target() + ": " + e.getMessage());
				left.add(swap);
				continue;
			}
			try {
				for (Path old : swap.old()) {
					Files.deleteIfExists(old);
				}
				Files.move(parked, swap.target(), StandardCopyOption.REPLACE_EXISTING);
				this.log.info("Updated " + swap.old().stream().map(path -> path.getFileName().toString()).collect(Collectors.joining(", ")) + " to " + swap.target().getFileName());
			} catch (IOException e) {
				left.add(new PendingSwap(swap.old(), parked, swap.target()));
			}
		}
		this.pending.clear();
		this.pending.addAll(left);
		if (left.isEmpty()) {
			this.version = null;
		}
		this.save();
		if (!left.isEmpty()) {
			this.launchHelper(left);
		}
	}

	private void discard() throws IOException {
		synchronized (this) {
			for (PendingSwap swap : this.pending) {
				Files.deleteIfExists(swap.staged());
			}
			this.pending.clear();
			this.version = null;
			this.save();
		}
	}

	private void verify(ReleaseAsset asset, Path file) throws IOException {
		if (asset.size() >= 0 && Files.size(file) != asset.size()) {
			throw new IOException(asset.name() + " downloaded with the wrong size");
		}
		if (asset.sha256() == null) {
			return;
		}
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			try (InputStream in = Files.newInputStream(file)) {
				byte[] buffer = new byte[8192];
				int read;
				while ((read = in.read(buffer)) > 0) {
					digest.update(buffer, 0, read);
				}
			}
			if (!HexUtil.encode(digest.digest()).equalsIgnoreCase(asset.sha256())) {
				throw new IOException(asset.name() + " failed its checksum");
			}
		} catch (NoSuchAlgorithmException e) {
			throw new IOException("SHA-256 isn't available", e);
		}
	}

	private void save() {
		Path file = this.dir.resolve(PENDING);
		try {
			if (this.pending.isEmpty()) {
				Files.deleteIfExists(file);
				return;
			}
			List<String> lines = new ArrayList<>();
			lines.add(this.version == null ? "" : this.version);
			for (PendingSwap swap : this.pending) {
				StringBuilder line = new StringBuilder(swap.old().get(0) + "\t" + swap.staged() + "\t" + swap.target());
				for (Path old : swap.old().subList(1, swap.old().size())) {
					line.append('\t').append(old);
				}
				lines.add(line.toString());
			}
			Files.createDirectories(this.dir);
			Files.write(file, lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			this.log.warn("Could not save the pending update list: " + e.getMessage());
		}
	}

	private void launchHelper(List<PendingSwap> swaps) {
		try {
			Path classes = this.dir.resolve("helper");
			Path classFile = classes.resolve(JarSwap.class.getName().replace('.', '/') + ".class");
			Files.createDirectories(classFile.getParent());
			try (InputStream in = JarSwap.class.getResourceAsStream(JarSwap.class.getSimpleName() + ".class")) {
				if (in == null) {
					throw new IOException("the swap helper class is missing");
				}
				Files.copy(in, classFile, StandardCopyOption.REPLACE_EXISTING);
			}
			List<String> command = new ArrayList<>(List.of(this.javaBinary(), "-cp", classes.toString(), JarSwap.class.getName(), Long.toString(ProcessHandle.current().pid())));
			for (PendingSwap swap : swaps) {
				command.add(swap.staged().toString());
				command.add(swap.target().toString());
				command.add(Integer.toString(swap.old().size()));
				for (Path old : swap.old()) {
					command.add(old.toString());
				}
			}
			new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(this.dir.resolve(SWAP_LOG).toFile()).start();
			this.log.info("The game still holds " + swaps.size() + " old jar(s), so a helper will swap them after it closes");
		} catch (IOException | RuntimeException e) {
			this.log.error("Could not start the update helper; the update will be tried again next time the game closes", e);
		}
	}

	private String javaBinary() {
		Path bin = Path.of(System.getProperty("java.home"), "bin");
		boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
		Path java = bin.resolve(windows ? "javaw.exe" : "java");
		return Files.isRegularFile(java) ? java.toString() : bin.resolve(windows ? "java.exe" : "java").toString();
	}
}
