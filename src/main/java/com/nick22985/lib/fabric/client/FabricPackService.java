package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.lib.platform.PackService;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.zip.CRC32;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FabricPackService implements PackService {
	private static final List<String> FOLDERS = List.of("atlases", "blockstates", "equipment", "font", "items", "lang", "models", "particles", "post_effect", "shaders", "sounds", "texts", "textures", "waypoint_style");
	private static final int TEXT_LIMIT = 1 << 20;
	private static final int PNG_HEADER = 24;

	@Override
	public List<ReloadReport> reloads() {
		return LibRuntime.INSTANCE.reloadLog().list();
	}

	@Override
	public void watch(Consumer<ReloadReport> listener) {
		LibRuntime.INSTANCE.reloads().enable();
		LibRuntime.INSTANCE.reloadLog().watch(report -> LibRuntime.INSTANCE.scheduler().client(() -> listener.accept(report)));
	}

	@Override
	public boolean reloading() {
		return LibRuntime.INSTANCE.reloads().active();
	}

	@Override
	public void reload() {
		Minecraft.getInstance().reloadResourcePacks();
	}

	@Override
	public CompletableFuture<List<PackContents>> scan() {
		List<Pack> packs = new ArrayList<>();
		for (Pack pack : Minecraft.getInstance().getResourcePackRepository().getSelectedPacks()) {
			if (this.source(pack) != null) {
				packs.add(0, pack);
			}
		}
		return LibRuntime.INSTANCE.scheduler().async(() -> {
			List<PackContents> out = new ArrayList<>();
			for (Pack pack : packs) {
				out.add(this.scan(pack));
			}
			return out;
		});
	}

	private String source(Pack pack) {
		if (pack.getPackSource() == PackSource.SERVER) {
			return "server";
		}
		if (pack.getPackSource() == PackSource.WORLD) {
			return "world";
		}
		return pack.getId().startsWith("file/") ? "local" : null;
	}

	private PackContents scan(Pack pack) {
		List<PackFile> files = new ArrayList<>();
		String error = null;
		//? if >=26.3 {
		List<PackResources> layers = pack.open().toList();
		try {
			for (PackResources layer : layers) {
				this.scan(layer, files);
			}
		} catch (RuntimeException e) {
			error = String.valueOf(e.getMessage());
		} finally {
			for (PackResources layer : layers) {
				layer.close();
			}
		}
		//?} else {
		/*try (PackResources resources = pack.open()) {
			this.scan(resources, files);
		} catch (RuntimeException e) {
			error = String.valueOf(e.getMessage());
		}
		*///?}
		return new PackContents(pack.getId(), pack.getTitle().getString(), this.source(pack), files, error);
	}

	private void scan(PackResources resources, List<PackFile> files) {
		for (String namespace : resources.getNamespaces(PackType.CLIENT_RESOURCES)) {
			for (String folder : FOLDERS) {
				//? if >=1.19.3 {
				resources.listResources(PackType.CLIENT_RESOURCES, namespace, folder, (id, supplier) -> {
					try (InputStream in = supplier.get()) {
						files.add(this.file(id, in));
					} catch (IOException | RuntimeException ignored) {
					}
				});
				//?} else if >=1.19 {
				/*for (Identifier id : resources.getResources(PackType.CLIENT_RESOURCES, namespace, folder, path -> true)) {
					this.read(resources, id, files);
				}
				*///?} else {
				/*for (Identifier id : resources.getResources(PackType.CLIENT_RESOURCES, namespace, folder, Integer.MAX_VALUE, path -> true)) {
					this.read(resources, id, files);
				}
				*///?}
			}
			//? if >=1.19.3 {
			var sounds = resources.getResource(PackType.CLIENT_RESOURCES, McIdUtil.of(namespace, "sounds.json"));
			if (sounds != null) {
				try (InputStream in = sounds.get()) {
					files.add(this.file(McIdUtil.of(namespace, "sounds.json"), in));
				} catch (IOException | RuntimeException ignored) {
				}
			}
			//?} else {
			/*Identifier sounds = McIdUtil.of(namespace, "sounds.json");
			if (resources.hasResource(PackType.CLIENT_RESOURCES, sounds)) {
				this.read(resources, sounds, files);
			}
			*///?}
		}
	}

	//? if <1.19.3 {
	/*private void read(PackResources resources, Identifier id, List<PackFile> files) {
		try (InputStream in = resources.getResource(PackType.CLIENT_RESOURCES, id)) {
			files.add(this.file(id, in));
		} catch (IOException | RuntimeException ignored) {
		}
	}
	*///?}

	private PackFile file(Identifier id, InputStream in) throws IOException {
		String path = id.toString();
		CRC32 crc = new CRC32();
		boolean keep = this.readsText(id.getPath());
		if (keep || path.endsWith(".json")) {
			byte[] bytes = in.readNBytes(TEXT_LIMIT);
			crc.update(bytes);
			long size = bytes.length + this.skip(in, crc);
			String text = size > TEXT_LIMIT ? null : new String(bytes, StandardCharsets.UTF_8);
			return new PackFile(path, size, -1, -1, keep ? text : null, this.contentHash(path, text, crc.getValue()));
		}
		if (id.getPath().endsWith(".png")) {
			byte[] header = in.readNBytes(PNG_HEADER);
			crc.update(header);
			long size = header.length + this.skip(in, crc);
			if (header.length == PNG_HEADER && header[12] == 'I' && header[13] == 'H' && header[14] == 'D' && header[15] == 'R') {
				return new PackFile(path, size, this.integer(header, 16), this.integer(header, 20), null, crc.getValue());
			}
			return new PackFile(path, size, -1, -1, null, crc.getValue());
		}
		long size = this.skip(in, crc);
		return new PackFile(path, size, -1, -1, null, crc.getValue());
	}

	private long contentHash(String path, String text, long raw) {
		if (text == null || !path.endsWith(".json")) {
			return raw;
		}
		try {
			CRC32 crc = new CRC32();
			crc.update(JsonUtil.canonical(JsonUtil.parse(text, true)).getBytes(StandardCharsets.UTF_8));
			return crc.getValue();
		} catch (JsonException | RuntimeException e) {
			return raw;
		}
	}

	private boolean readsText(String path) {
		return path.endsWith(".mcmeta") || path.equals("sounds.json") || (path.startsWith("font/") || path.startsWith("atlases/")) && path.endsWith(".json");
	}

	private long skip(InputStream in, CRC32 crc) throws IOException {
		byte[] buffer = new byte[8192];
		long total = 0;
		int read;
		while ((read = in.read(buffer)) > 0) {
			crc.update(buffer, 0, read);
			total += read;
		}
		return total;
	}

	private int integer(byte[] bytes, int offset) {
		return (bytes[offset] & 0xFF) << 24 | (bytes[offset + 1] & 0xFF) << 16 | (bytes[offset + 2] & 0xFF) << 8 | bytes[offset + 3] & 0xFF;
	}
}
