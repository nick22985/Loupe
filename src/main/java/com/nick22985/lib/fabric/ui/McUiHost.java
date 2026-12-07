package com.nick22985.lib.fabric.ui;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McClientUtil;
import com.nick22985.lib.fabric.util.McInputUtil;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.platform.SoundService;
import com.nick22985.lib.platform.SystemService;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Modifiers;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.tool.ToolTab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class McUiHost extends McTextMetrics implements UiHost {
	private static final long SWITCH_WINDOW = 3000;

	private final SoundService sounds;
	private final SystemService system;
	private UiScreen switchingFrom;
	private long switchingUntil;
	private ToolTab lastTool;

	public McUiHost(SoundService sounds, SystemService system) {
		this.sounds = sounds;
		this.system = system;
	}

	private static void onClient(Runnable task) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.isSameThread()) {
			task.run();
		} else {
			mc.execute(task);
		}
	}

	public HostScreen hostOf(UiScreen screen) {
		Screen current = McClientUtil.screen();
		while (current instanceof HostScreen host) {
			if (host.ui() == screen) {
				return host;
			}
			current = host.parent();
		}
		return null;
	}

	@Override
	public int screenWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	@Override
	public int screenHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	@Override
	public String clipboard() {
		return this.system.clipboard();
	}

	@Override
	public void setClipboard(String text) {
		this.system.setClipboard(text);
	}

	@Override
	public void playClick() {
		this.sounds.click();
	}

	@Override
	public void open(UiScreen screen) {
		for (ToolTab tool : this.tools()) {
			if (tool.current().test(screen)) {
				this.lastTool = tool;
				break;
			}
		}
		onClient(() -> {
			Screen current = McClientUtil.screen();
			UiScreen from = this.switchingFrom;
			this.switchingFrom = null;
			boolean replacing = from != null && System.currentTimeMillis() <= this.switchingUntil && current instanceof HostScreen && ((HostScreen) current).ui() == from;
			McClientUtil.setScreen(new HostScreen(screen, replacing ? ((HostScreen) current).parent() : current, this));
		});
	}

	@Override
	public void replace(UiScreen screen) {
		onClient(() -> {
			Screen current = McClientUtil.screen();
			Screen parent = current instanceof HostScreen host ? host.parent() : current;
			McClientUtil.setScreen(new HostScreen(screen, parent, this));
		});
	}

	@Override
	public void close(UiScreen screen) {
		onClient(() -> {
			HostScreen host = this.hostOf(screen);
			if (host != null) {
				McClientUtil.setScreen(host.parent());
			}
		});
	}

	@Override
	public boolean isKeyDown(int key) {
		return McInputUtil.isDown(key);
	}

	@Override
	public Modifiers modifiers() {
		return McInputUtil.currentModifiers();
	}

	@Override
	public long millis() {
		return System.currentTimeMillis();
	}

	@Override
	public String translate(String key, Object... args) {
		return I18n.get(key, args);
	}

	@Override
	public boolean hasTranslation(String key) {
		return Language.getInstance().has(key);
	}

	@Override
	public List<ToolTab> tools() {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		return kernel == null ? List.of() : kernel.registries().get(ToolTab.REGISTRY).values();
	}

	@Override
	public ToolTab lastTool() {
		return this.lastTool;
	}

	@Override
	public void switching(UiScreen from) {
		this.switchingFrom = from;
		this.switchingUntil = System.currentTimeMillis() + SWITCH_WINDOW;
	}

	@Override
	public void toast(Text title, Text message) {
		onClient(() -> McClientUtil.toast(McTextUtil.toMc(title), McTextUtil.toMc(message)));
	}
}
