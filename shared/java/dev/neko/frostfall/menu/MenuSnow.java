package dev.neko.frostfall.menu;

import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Canvas;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Snow on the game's own screens. One field is shared so that it keeps falling from screen to screen. */
public final class MenuSnow {
	public static final SnowField FIELD = new SnowField();
	private static final Map<AbstractWidget, Pile> PILES = new HashMap<>();
	private static long last;

	private MenuSnow() {
	}

	public static boolean wants(Screen screen) {
		return !(screen instanceof ChatScreen);
	}

	private static boolean active(Screen screen) {
		return Features.MENU_SNOW.on() && (Features.MENU_SNOW.inventories.on || !(screen instanceof AbstractContainerScreen));
	}

	public static void opened() {
		PILES.clear();
	}

	/** Behind the buttons: moves everything and draws the distant half. */
	public static void behind(Canvas c, Screen screen, List<AbstractWidget> widgets, float mx, float my) {
		if (!active(screen)) return;
		long now = System.nanoTime();
		float dt = Math.min((now - last) / 1e9f, 0.1f);
		last = now;
		List<SnowField.Edge> edges = new ArrayList<>();
		if (Features.MENU_SNOW.piles.on) {
			for (AbstractWidget w : widgets) {
				if (!(w instanceof AbstractButton) || !Game.visible(w) || w.getHeight() > 24) continue;
				Pile pile = PILES.computeIfAbsent(w, k -> new Pile());
				pile.grow(w.getWidth(), Math.min(Features.MENU_SNOW.pileHeight.get(), 9), dt);
				if (w.isHovered()) pile.shake(FIELD, w.getX(), w.getY(), Math.min(dt * 14, 1));
				edges.add(new SnowField.Edge(w.getX(), w.getY(), w.getWidth(), pile));
			}
		}
		FIELD.update(dt, c.width, c.height, mx, my, edges);
		FIELD.draw(c, 0, screen instanceof AbstractContainerScreen ? 1.1f : 0.6f);
	}

	/** In front of the buttons: lying snow and the close flakes. */
	public static void front(Canvas c, Screen screen) {
		if (!active(screen)) return;
		PILES.forEach((w, pile) -> {
			if (Game.visible(w)) pile.draw(c, w.getX(), w.getY(), 0xF5FFFFFF);
		});
		FIELD.drawPowder(c);
		if (!(screen instanceof AbstractContainerScreen)) FIELD.draw(c, 0.6f, 1.1f);
	}
}
