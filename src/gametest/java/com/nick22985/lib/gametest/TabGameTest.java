package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.tab.InventoryTabs;
import com.nick22985.lib.ui.tab.TabAnchor;
import com.nick22985.lib.ui.tab.TabPosition;
import com.nick22985.lib.util.TabUtil;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public class TabGameTest implements FabricClientGameTest {
	private static final int PANEL_HEIGHT = 166;
	private static final int RECIPE_BOOK_SPAN = 180;

	@Override
	@SuppressWarnings("unchecked")
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Setting<TabPosition> position = (Setting<TabPosition>) kernel.config().section("creative-tabs").setting("position");
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(40);

			this.openInventory(context);
			this.expectScreen(context, "CreativeModeInventoryScreen");
			context.takeScreenshot("tabs-creative");
			this.clickTab(context, 2, 0);
			this.expectScreen(context, "ClientChestScreen");
			context.takeScreenshot("tabs-client-chest");
			this.clickTab(context, 2, 0);
			this.expectScreen(context, "CreativeModeInventoryScreen");
			this.clickTab(context, 2, 1);
			this.expectScreen(context, "ContainerScreen");
			context.takeScreenshot("tabs-ender-chest");
			this.close(context);

			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(20);
			this.openInventory(context);
			this.expectScreen(context, "InventoryScreen");
			context.takeScreenshot("tabs-survival");
			this.click(context, context.computeOnClient(client -> {
				AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) this.screen(client);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(accessor.nick22985lib$leftPos() + 114) * scale, (client.getWindow().getGuiScaledHeight() / 2 - 13) * scale};
			}));
			context.takeScreenshot("tabs-recipe-book");
			this.clickTab(context, 2, 0);
			this.expectScreen(context, "ClientChestScreen");
			this.close(context);

			context.runOnClient(client -> position.set(TabPosition.HIDDEN));
			if (!kernel.services().get(InventoryTabs.class).position().hidden()) {
				throw new AssertionError("The hidden position didn't apply");
			}
			this.openInventory(context);
			this.clickTab(context, 2, 0);
			this.expectScreen(context, "InventoryScreen");
			context.takeScreenshot("tabs-hidden");
			this.close(context);
			context.runOnClient(client -> position.set(TabPosition.SIDE));
		}
	}

	private void clickTab(ClientGameTestContext context, int count, int index) {
		this.click(context, context.computeOnClient(client -> {
			Rect rect = TabUtil.layout(this.panel(client), count).get(index);
			double scale = client.getWindow().getGuiScale();
			return new double[] {(rect.x() + rect.width() / 2.0) * scale, (rect.y() + rect.height() / 2.0) * scale};
		}));
	}

	private Rect panel(Minecraft client) {
		Object screen = this.screen(client);
		if (screen instanceof HostScreen && ((HostScreen) screen).ui() instanceof TabAnchor) {
			return ((TabAnchor) ((HostScreen) screen).ui()).tabAnchor();
		}
		if (!(screen instanceof AbstractContainerScreen)) {
			throw new AssertionError("No inventory open: " + screen);
		}
		AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
		int left = accessor.nick22985lib$leftPos();
		int width = accessor.nick22985lib$imageWidth();
		boolean book = left > (client.getWindow().getGuiScaledWidth() - width) / 2;
		return new Rect(book ? left - RECIPE_BOOK_SPAN : left, accessor.nick22985lib$topPos(), book ? width + RECIPE_BOOK_SPAN : width, PANEL_HEIGHT);
	}

	private void click(ClientGameTestContext context, double[] point) {
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
	}

	private void openInventory(ClientGameTestContext context) {
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
	}

	private void expectScreen(ClientGameTestContext context, String name) {
		String shown = context.computeOnClient(client -> {
			Object screen = this.screen(client);
			return screen instanceof HostScreen ? ((HostScreen) screen).ui().getClass().getSimpleName() : screen == null ? null : screen.getClass().getSimpleName();
		});
		if (!name.equals(shown)) {
			throw new AssertionError("Expected " + name + " but the screen was " + shown);
		}
	}

	private void close(ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.waitTicks(2);
	}

	private Object screen(Minecraft client) {
		//? if >=26.2 {
		return client.gui.screen();
		//?} else
		//return client.screen;
	}
}
