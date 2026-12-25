package dev.neko.frostfall.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Small calls that are named differently in each game version. */
public final class Game {
	private Game() {
	}

	public static void open(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}

	public static Screen screen() {
		return Minecraft.getInstance().gui.screen();
	}

	public static Screen options(Screen parent) {
		return new OptionsScreen(parent, Minecraft.getInstance().options);
	}

	public static RenderType cutout(Identifier texture) {
		return RenderTypes.entityCutout(texture);
	}

	public static boolean visible(AbstractWidget widget) {
		return widget.isVisible();
	}
}
