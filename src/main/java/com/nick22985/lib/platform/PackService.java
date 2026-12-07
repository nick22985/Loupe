package com.nick22985.lib.platform;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public interface PackService {
	List<ReloadReport> reloads();

	void watch(Consumer<ReloadReport> listener);

	boolean reloading();

	void reload();

	CompletableFuture<List<PackContents>> scan();
}
