package com.nick22985.lib.ui.widget;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PixelSprites;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.util.DrawUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public class MultiDropdown<T> extends Button {
	private final List<T> values;
	private final Function<T, Text> labeler;
	private final Function<List<T>, Text> summary;
	private final Consumer<List<T>> onChange;
	private final List<T> selected = new ArrayList<>();
	private T exclusive;
	private int columns = 1;
	private PopoverMenu menu;

	public MultiDropdown(List<T> values, List<T> selected, Function<T, Text> labeler, Function<List<T>, Text> summary, Consumer<List<T>> onChange) {
		super(Text.EMPTY, button -> {
		});
		this.values = List.copyOf(values);
		this.labeler = labeler;
		this.summary = summary;
		this.onChange = onChange;
		this.choose(selected);
	}

	public MultiDropdown<T> exclusive(T exclusive) {
		this.exclusive = exclusive;
		this.choose(this.chosen());
		return this;
	}

	public MultiDropdown<T> columns(int columns) {
		this.columns = columns;
		return this;
	}

	public List<T> chosen() {
		return List.copyOf(this.selected);
	}

	public MultiDropdown<T> choose(List<T> chosen) {
		this.selected.clear();
		for (T value : this.values) {
			if (chosen.contains(value)) {
				this.selected.add(value);
			}
		}
		if (this.exclusive != null && this.selected.contains(this.exclusive) && this.selected.size() > 1) {
			this.selected.clear();
			this.selected.add(this.exclusive);
		}
		if (this.selected.isEmpty() && this.exclusive != null) {
			this.selected.add(this.exclusive);
		}
		this.label(this.summary.apply(this.chosen()));
		if (this.menu != null) {
			this.menu.options(this.options());
		}
		return this;
	}

	@Override
	public void press() {
		UiScreen screen = this.screen();
		if (screen == null) {
			return;
		}
		double[] origin = screen.localize(this, 0, 0);
		int screenX = (int) Math.round(this.x - origin[0]);
		int screenY = (int) Math.round(this.bottom() - origin[1]);
		this.menu = new PopoverMenu(screenX, screenY, false, this.options()).columns(this.columns).minWidth(this.width).toggles();
		screen.openOverlay(this.menu);
	}

	private List<MenuOption> options() {
		List<MenuOption> options = new ArrayList<>();
		for (T value : this.values) {
			options.add(MenuOption.of(this.labeler.apply(value), () -> this.toggle(value)).checked(this.selected.contains(value)));
		}
		return options;
	}

	public void toggle(T value) {
		List<T> chosen = new ArrayList<>(this.selected);
		if (chosen.contains(value)) {
			chosen.remove(value);
		} else if (value.equals(this.exclusive)) {
			chosen.clear();
			chosen.add(value);
		} else {
			chosen.remove(this.exclusive);
			chosen.add(value);
		}
		this.choose(chosen);
		this.onChange.accept(this.chosen());
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.render(canvas, mouseX, mouseY, delta);
		int arrowWidth = DrawUtil.spriteWidth(PixelSprites.DOWN);
		DrawUtil.sprite(canvas, PixelSprites.DOWN, this.x + this.width - arrowWidth - 4, this.y + (this.height - DrawUtil.spriteHeight(PixelSprites.DOWN)) / 2, this.interactive() ? Theme.LABEL : Theme.DIM);
	}
}
