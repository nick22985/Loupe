package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.text.Text;
import java.util.AbstractList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class McTooltipLines extends AbstractList<Text> {
	private final List<Component> lines;

	public McTooltipLines(List<Component> lines) {
		this.lines = lines;
	}

	@Override
	public Text get(int index) {
		return McTextUtil.fromMc(this.lines.get(index));
	}

	@Override
	public int size() {
		return this.lines.size();
	}

	@Override
	public Text set(int index, Text element) {
		Text previous = this.get(index);
		this.lines.set(index, McTextUtil.toMc(element));
		return previous;
	}

	@Override
	public void add(int index, Text element) {
		this.lines.add(index, McTextUtil.toMc(element));
	}

	@Override
	public Text remove(int index) {
		Text previous = this.get(index);
		this.lines.remove(index);
		return previous;
	}
}
