package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.fabric.util.McPackEntryUtil;
import com.nick22985.lib.fabric.util.McPackUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.lib.platform.PackService;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.util.HashUtil;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.OggUtil;
import com.nick22985.lib.util.PackRefUtil;
import com.nick22985.lib.util.PngUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FabricPackService implements PackService {
	private static final int TEXT_LIMIT = 1 << 20;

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
		List<PackFile> loose = List.of();
		String error = null;
		//? if >=26.3 {
		List<PackResources> layers = pack.open().toList();
		try {
			for (PackResources layer : layers) {
				this.scan(layer, files);
			}
			loose = McPackEntryUtil.entries(layers);
		} catch (RuntimeException e) {
			error = String.valueOf(e.getMessage());
		} finally {
			for (PackResources layer : layers) {
				layer.close();
			}
		}
		//?} else {
		/*List<PackResources> layers;
		try (PackResources resources = pack.open()) {
			layers = List.of(resources);
			this.scan(resources, files);
			loose = McPackEntryUtil.entries(layers);
		} catch (RuntimeException e) {
			layers = List.of();
			error = String.valueOf(e.getMessage());
		}
		*///?}
		Map<String, Long> vanilla = Map.of();
		Set<String> found = null;
		try {
			vanilla = this.vanilla(files);
			found = this.found(files, Set.copyOf(McPackUtil.ids(layers)));
		} catch (RuntimeException ignored) {
		}
		return new PackContents(pack.getId(), pack.getTitle().getString(), this.source(pack), files, error, loose, vanilla, found);
	}

	private PackResources vanillaPack() {
		//? if >=26.3 {
		return Minecraft.getInstance().getVanillaPackResources().fullResources();
		//?} else if >=1.19.3 {
		/*return Minecraft.getInstance().getVanillaPackResources();
		*///?} else
		//return Minecraft.getInstance().getClientPackSource().getVanillaPack();
	}

	private Map<String, Long> vanilla(List<PackFile> files) {
		Map<String, Long> out = new HashMap<>();
		PackResources pack = this.vanillaPack();
		for (PackFile file : files) {
			Identifier id = McIdUtil.tryParse(file.path());
			if (id == null) {
				continue;
			}
			//? if >=1.19.3 {
			var supplier = pack.getResource(PackType.CLIENT_RESOURCES, id);
			if (supplier == null) {
				continue;
			}
			try (InputStream in = supplier.get()) {
				out.put(file.path(), this.file(id, in).hash());
			} catch (IOException | RuntimeException ignored) {
			}
			//?} else {
			/*if (!pack.hasResource(PackType.CLIENT_RESOURCES, id)) {
				continue;
			}
			try (InputStream in = pack.getResource(PackType.CLIENT_RESOURCES, id)) {
				out.put(file.path(), this.file(id, in).hash());
			} catch (IOException | RuntimeException ignored) {
			}
			*///?}
		}
		return out;
	}

	private Set<String> found(List<PackFile> files, Set<String> ids) {
		Set<String> own = new HashSet<>();
		for (PackFile file : files) {
			own.add(file.path());
		}
		Set<String> generated = this.generated(files);
		Set<String> found = new HashSet<>();
		ResourceManager manager = Minecraft.getInstance().getResourceManager();
		for (PackFile file : files) {
			String local = file.path().substring(file.path().indexOf(':') + 1);
			if ((local.startsWith("textures/block/") || local.startsWith("textures/item/")) && local.endsWith(".png") && this.elsewhere(manager, file.path(), ids)) {
				found.add(file.path());
			}
			for (String ref : file.refs()) {
				if (!own.contains(ref) && !found.contains(ref) && (generated.contains(ref) || this.elsewhere(manager, ref, Set.of()))) {
					found.add(ref);
				}
			}
		}
		return found;
	}

	private Set<String> generated(List<PackFile> files) {
		Set<String> out = new HashSet<>();
		for (PackFile file : files) {
			if (file.path().contains(":atlases/") && file.text() != null) {
				try {
					out.addAll(PackRefUtil.generated(JsonUtil.parse(file.text(), true)));
				} catch (JsonException | RuntimeException ignored) {
				}
			}
		}
		//? if >=1.19.3 {
		this.vanillaPack().listResources(PackType.CLIENT_RESOURCES, "minecraft", "atlases", (id, supplier) -> {
			try (InputStream in = supplier.get()) {
				out.addAll(PackRefUtil.generated(JsonUtil.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), true)));
			} catch (IOException | JsonException | RuntimeException ignored) {
			}
		});
		//?}
		return out;
	}

	private boolean elsewhere(ResourceManager manager, String path, Set<String> ids) {
		Identifier id = McIdUtil.tryParse(path);
		if (id == null) {
			return false;
		}
		//? if >=1.19 {
		for (Resource resource : manager.getResourceStack(id)) {
			if (!ids.contains(resource.sourcePackId())) {
				return true;
			}
		}
		return false;
		//?} else {
		/*boolean other = false;
		try {
			for (Resource resource : manager.getResources(id)) {
				other |= !ids.contains(resource.getSourceName());
				resource.close();
			}
		} catch (IOException | RuntimeException ignored) {
		}
		return other;
		*///?}
	}

	private void scan(PackResources resources, List<PackFile> files) {
		for (String namespace : resources.getNamespaces(PackType.CLIENT_RESOURCES)) {
			for (String folder : PackRefUtil.FOLDERS) {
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
		String local = id.getPath();
		MessageDigest digest = HashUtil.digest();
		boolean keep = this.readsText(local);
		if (keep || local.endsWith(".json")) {
			byte[] bytes = in.readNBytes(TEXT_LIMIT);
			digest.update(bytes);
			long size = bytes.length + this.skip(in, digest);
			if (size > TEXT_LIMIT) {
				return new PackFile(path, size, -1, -1, null, HashUtil.value(digest));
			}
			String text = new String(bytes, StandardCharsets.UTF_8);
			Object root;
			try {
				root = JsonUtil.parse(text, true);
			} catch (JsonException e) {
				return new PackFile(path, size, -1, -1, keep ? text : null, HashUtil.value(digest), List.of(), PackRefUtil.error(text, e), 0);
			} catch (RuntimeException e) {
				return new PackFile(path, size, -1, -1, keep ? text : null, HashUtil.value(digest));
			}
			long hash = local.endsWith(".json") ? this.contentHash(root) : HashUtil.value(digest);
			return new PackFile(path, size, -1, -1, keep ? text : null, hash, PackRefUtil.refs(path, root), null, 0);
		}
		if (local.endsWith(".png")) {
			byte[] header = in.readNBytes(PngUtil.HEADER);
			digest.update(header);
			long size = header.length + this.skip(in, digest);
			int[] dimensions = PngUtil.size(header);
			return dimensions == null ? new PackFile(path, size, -1, -1, null, HashUtil.value(digest)) : new PackFile(path, size, dimensions[0], dimensions[1], null, HashUtil.value(digest));
		}
		if (local.endsWith(".ogg")) {
			byte[] header = in.readNBytes(OggUtil.HEADER);
			digest.update(header);
			long size = header.length + this.skip(in, digest);
			return new PackFile(path, size, -1, -1, null, HashUtil.value(digest), List.of(), null, OggUtil.channels(header));
		}
		long size = this.skip(in, digest);
		return new PackFile(path, size, -1, -1, null, HashUtil.value(digest));
	}

	private long contentHash(Object root) {
		return HashUtil.hash(JsonUtil.canonical(root).getBytes(StandardCharsets.UTF_8));
	}

	private boolean readsText(String path) {
		return path.endsWith(".mcmeta") || path.equals("sounds.json") || (path.startsWith("font/") || path.startsWith("atlases/")) && path.endsWith(".json");
	}

	private long skip(InputStream in, MessageDigest digest) throws IOException {
		byte[] buffer = new byte[8192];
		long total = 0;
		int read;
		while ((read = in.read(buffer)) > 0) {
			digest.update(buffer, 0, read);
			total += read;
		}
		return total;
	}
}
