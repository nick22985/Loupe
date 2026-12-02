package com.nick22985.nbteditor.api.target;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.platform.Hit;
import java.util.Optional;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public interface TargetResolver {
	RegistryKey<TargetResolver> REGISTRY = RegistryKey.of("target_resolver", TargetResolver.class);

	Optional<Target> resolve(Hit hit);
}
