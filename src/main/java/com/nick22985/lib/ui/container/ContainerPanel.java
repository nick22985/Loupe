package com.nick22985.lib.ui.container;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.text.Text;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record ContainerPanel(Function<ContainerInfo, List<Text>> lines, Consumer<ContainerInfo> onClick) {
	public static final RegistryKey<ContainerPanel> REGISTRY = RegistryKey.of("container_panel", ContainerPanel.class);
}
