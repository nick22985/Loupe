package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.data.GameVersion;
import com.nick22985.lib.data.ModelEntry;
import com.nick22985.lib.data.ModelJsonCache;
import com.nick22985.lib.data.PackModel;
import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.util.ItemModelUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ModelTextures {
	private final Map<PackModel, List<ModelTexture>> models;
	private final Map<String, List<String>> twins;
	private final Map<String, ModelTexture> read;
	private final Map<String, List<PackModel>> users = new HashMap<>();
	private final Map<PackModel, Set<ModelFlag>> flags = new HashMap<>();
	private final Map<PackModel, Long> memory = new HashMap<>();
	private final Map<ModelFlag, Integer> counts = new EnumMap<>(ModelFlag.class);

	private ModelTextures(Map<PackModel, List<ModelTexture>> models, Map<String, List<String>> twins, Map<String, ModelTexture> read) {
		this.models = models;
		this.twins = twins;
		this.read = read;
		for (Map.Entry<PackModel, List<ModelTexture>> entry : models.entrySet()) {
			Set<ModelFlag> found = EnumSet.noneOf(ModelFlag.class);
			long bytes = 0;
			for (ModelTexture texture : entry.getValue()) {
				found.addAll(this.flags(texture));
				bytes += texture.memory();
				this.users.computeIfAbsent(texture.id(), key -> new ArrayList<>()).add(entry.getKey());
			}
			this.flags.put(entry.getKey(), found);
			this.memory.put(entry.getKey(), bytes);
			for (ModelFlag flag : found) {
				this.counts.merge(flag, 1, Integer::sum);
			}
		}
	}

	public static ModelTextures empty() {
		return new ModelTextures(Map.of(), Map.of(), Map.of());
	}

	public static ModelTextures create(ResourceService resources, GameVersion version, List<ModelEntry> entries, Collection<String> packs, AtomicInteger done) {
		ModelJsonCache cache = new ModelJsonCache(resources);
		Map<String, ModelTexture> read = new HashMap<>();
		Map<PackModel, List<ModelTexture>> models = new HashMap<>();
		for (ModelEntry entry : entries) {
			done.incrementAndGet();
			if (models.containsKey(entry.model())) {
				continue;
			}
			List<ModelTexture> textures = new ArrayList<>();
			for (String id : ItemModelUtil.textures(cache, entry.model(), version)) {
				textures.add(read.computeIfAbsent(id, key -> ModelTexture.load(resources, key)));
			}
			models.put(entry.model(), List.copyOf(textures));
		}
		Map<String, List<String>> copies = new HashMap<>();
		for (ModelTexture texture : read.values()) {
			if (texture.found() && packs.contains(texture.pack())) {
				copies.computeIfAbsent(texture.pack() + "\n" + texture.hash() + ":" + texture.bytes(), key -> new ArrayList<>()).add(texture.id());
			}
		}
		Map<String, List<String>> twins = new HashMap<>();
		for (List<String> group : copies.values()) {
			if (group.size() < 2) {
				continue;
			}
			group.sort(null);
			for (String id : group) {
				List<String> others = new ArrayList<>(group);
				others.remove(id);
				twins.put(id, List.copyOf(others));
			}
		}
		return new ModelTextures(models, twins, read);
	}

	public List<ModelTexture> textures(PackModel model) {
		return this.models.getOrDefault(model, List.of());
	}

	public List<String> twins(String id) {
		return this.twins.getOrDefault(id, List.of());
	}

	public ModelTexture texture(String id) {
		return this.read.get(id);
	}

	public List<PackModel> users(String id) {
		List<PackModel> out = new ArrayList<>(this.users.getOrDefault(id, List.of()));
		out.sort(Comparator.comparing(PackModel::label));
		return out;
	}

	public List<ModelTexture> duplicates(PackModel model) {
		List<ModelTexture> out = new ArrayList<>();
		for (ModelTexture texture : this.textures(model)) {
			if (this.twins.containsKey(texture.id())) {
				out.add(texture);
			}
		}
		return out;
	}

	public Set<ModelFlag> flags(ModelTexture texture) {
		if (!texture.found()) {
			return EnumSet.of(ModelFlag.MISSING);
		}
		Set<ModelFlag> out = EnumSet.noneOf(ModelFlag.class);
		if (texture.big()) {
			out.add(ModelFlag.BIG);
		}
		if (this.twins.containsKey(texture.id())) {
			out.add(ModelFlag.DUPLICATE);
		}
		if (texture.animated()) {
			out.add(ModelFlag.ANIMATED);
		}
		return out;
	}

	public Set<ModelFlag> flags(PackModel model) {
		return this.flags.getOrDefault(model, Set.of());
	}

	public boolean has(PackModel model, ModelFlag flag) {
		return this.flags(model).contains(flag);
	}

	public long memory(PackModel model) {
		return this.memory.getOrDefault(model, 0L);
	}

	public int count(ModelFlag flag) {
		return this.counts.getOrDefault(flag, 0);
	}
}
