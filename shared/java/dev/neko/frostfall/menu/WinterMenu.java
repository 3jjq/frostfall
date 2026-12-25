package dev.neko.frostfall.menu;

import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Advent;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs;
import dev.neko.frostfall.gfx.Glyphs.Face;
import dev.neko.frostfall.hud.Hud;
import dev.neko.frostfall.ui.ClickGui;
import dev.neko.frostfall.ui.Motion;
import dev.neko.frostfall.ui.Theme;
import dev.neko.frostfall.ui.Ui;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** The winter main menu. Takes the place of the title screen while the feature is on. */
public final class WinterMenu extends Ui {
	private static final float BW = 236, BH = 36;
	/** The intro only plays once per start of the game. */
	private static boolean seen;

	private record Entry(String label, String hint, String icon, boolean active, Runnable action) {
	}

	private final List<Pile> piles = new ArrayList<>();
	private final Pile[] dock = {new Pile(), new Pile(), new Pile(), new Pile(), new Pile()};
	private float age = seen ? 1.2f : 0;

	private WinterMenu() {
		super("Main menu");
		for (int i = 0; i < 3; i++) piles.add(new Pile());
	}

	/** Swaps the title screen for the winter menu. */
	public static Screen replace(Screen screen) {
		boolean title = screen instanceof TitleScreen || screen == null && Minecraft.getInstance().level == null;
		return title && Features.MAIN_MENU.on() ? new WinterMenu() : screen;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void frame() {
		if (!Features.MAIN_MENU.on()) {
			Game.open(new TitleScreen());
			return;
		}
		age += dt;
		if (age > 1) seen = true;
		backdrop(0);
		// darkens the left side so that the buttons stand out
		c.gradient(0, 0, vw * 0.55f, vh, 0, Col.argb(0.58f, 0x040814), Col.argb(0, 0x040814));

		boolean multi = minecraft.allowsMultiplayer();
		Entry[] entries = {
			new Entry("Singleplayer", "Your worlds", "user", true, () -> Game.open(new SelectWorldScreen(this))),
			new Entry("Multiplayer", multi ? "Servers and LAN" : "Not available for this account", "users", multi,
				() -> Game.open(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))),
			new Entry("Realms", multi ? "Play with friends" : "Not available for this account", "globe", multi, () -> Game.open(new com.mojang.realmsclient.RealmsMainScreen(this))),
		};
		float x = Math.max(44, vw * 0.075f), y = vh * 0.5f - 26;

		List<SnowField.Edge> edges = new ArrayList<>();
		var snow = Features.MENU_SNOW;
		boolean pileUp = snow.on() && snow.piles.on;
		if (pileUp) {
			for (int i = 0; i < 3; i++) edges.add(edge(piles.get(i), x, y + i * (BH + 13), BW));
			for (int i = 0; i < dock.length; i++) edges.add(edge(dock[i], x + i * 49, y + 3 * (BH + 13) + 4, 40));
		}
		MenuSnow.FIELD.update(dt, vw, vh, mx, my, edges);
		if (snow.on()) MenuSnow.FIELD.draw(c, 0, 0.62f);

		title(x, y - 78);
		for (int i = 0; i < entries.length; i++) entry(entries[i], i, x, y + i * (BH + 13), pileUp);
		dock(x, y + 3 * (BH + 13) + 4, pileUp);
		corners();
		MenuSnow.FIELD.drawPowder(c);
		if (snow.on()) MenuSnow.FIELD.draw(c, 0.62f, 1.1f);
		if (age < 0.9f && !seen) c.rect(-2, -2, vw + 4, vh + 4, 0, Col.argb(1 - Motion.outCubic(age / 0.9f), 0x03060F));
	}

	private SnowField.Edge edge(Pile pile, float x, float y, float w) {
		pile.grow(w - 14, Features.MENU_SNOW.pileHeight.get(), dt);
		return new SnowField.Edge(x + 7, y, w - 14, pile);
	}

	private float in(int order) {
		return Motion.outCubic((age - 0.25f - order * 0.08f) * 1.8f);
	}

	private void title(float x, float y) {
		float t = in(0);
		c.pushAlpha(t);
		c.push();
		c.translate((1 - t) * -24, 0);
		float glow = Features.INTERFACE.glow.get(), breathe = 0.75f + 0.25f * (float) Math.sin(time * 1.1f);
		String name = "Frostfall";
		c.textGlow(Face.DISPLAY, name, x - 2, y, 52, 0.55f * glow * breathe, Theme.accent, Theme.second);
		c.text(Face.DISPLAY, name, x - 2, y, 52, 0xFFFFFFFF, Col.mix(0xFFFFFFFF, Theme.accent, 0.5f));
		int days = Hud.daysLeft(LocalDate.now());
		c.text(Face.BODY, days == 0 ? "Merry Christmas, " + minecraft.getUser().getName() : days + (days == 1 ? " day" : " days") + " until Christmas Eve", x, y + 38, 13, 0xFFD5E4F7);
		c.pop();
		c.popAlpha();
	}

	private void entry(Entry e, int i, float x, float y, boolean snowy) {
		float t = in(i + 1);
		boolean over = e.active && hover(x, y, BW, BH);
		float hv = motion.to("entry" + i, over);
		c.pushAlpha(t * (e.active ? 1 : 0.5f));
		c.push();
		c.translate((1 - t) * -30 + hv * 5, 0);
		c.glow(x, y, BW, BH, 12, 14 + 10 * hv, Theme.glow(Theme.accent, 0.08f + 0.42f * hv), Theme.glow(Theme.second, 0.08f + 0.42f * hv));
		c.rect(x, y, BW, BH, 12, Col.argb(0.62f, 0x0B1530));
		c.gradient(x, y, BW, BH, 12, Col.fade(Theme.accent, 0.16f + 0.74f * hv), Col.fade(Theme.second, 0.08f + 0.78f * hv));
		c.gradientV(x, y, BW, BH, 12, Theme.white(0.14f), Theme.white(0));
		c.outlineV(x, y, BW, BH, 12, 1, Theme.white(0.36f + 0.3f * hv), Theme.white(0.08f + 0.2f * hv));
		int ink = Col.mix(0xFFF2F7FF, 0xFF071020, hv), soft = Col.mix(0xFF9FB4D3, 0xFF1C2C49, hv);
		c.icon(e.icon, x + 23, y + BH / 2, 17, Col.mix(Theme.accent, 0xFF071020, hv));
		c.text(Face.BOLD, e.label, x + 44, y + BH / 2 - 4.5f, 13, ink);
		c.text(Face.BODY, e.hint, x + 44, y + BH / 2 + 8, 8.2f, soft);
		c.icon("right", x + BW - 20 + 4 * hv, y + BH / 2, 11, Col.fade(ink, 0.35f + 0.65f * hv));
		if (snowy) {
			if (over) piles.get(i).shake(MenuSnow.FIELD, x + 7, y, Math.min(dt * 12, 1));
			piles.get(i).draw(c, x + 7, y, 0xFAFFFFFF);
		}
		c.pop();
		c.popAlpha();
		if (e.active && clicked(x, y, BW, BH)) {
			tick(1);
			e.action.run();
		}
	}

	private void dock(float x, float y, boolean snowy) {
		boolean modMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		String[] icons = {"gear", "gift", "palette", "mods", "power"};
		String[] names = {"Options", "Advent calendar", "Frostfall settings", modMenu ? "Mods" : "Install Mod Menu to see your mods here", "Quit"};
		for (int i = 0; i < icons.length; i++) {
			float t = in(4 + i), px = x + i * 49, s = 40;
			boolean active = i != 3 || modMenu, over = hover(px, y, s, s);
			float hv = motion.to("dock" + i, over);
			int tone = i == 4 ? 0xFFFF7D8C : i % 2 == 0 ? Theme.accent : Theme.second;
			c.pushAlpha(t * (active ? 1 : 0.45f));
			c.push();
			c.translate(0, (1 - t) * 16 - 2 * hv);
			c.glow(px, y, s, s, 12, 12 + 6 * hv, Theme.glow(tone, 0.06f + 0.4f * hv));
			c.rect(px, y, s, s, 12, Col.argb(0.62f, 0x0B1530));
			c.rect(px, y, s, s, 12, Col.fade(tone, 0.10f + 0.25f * hv));
			c.outlineV(px, y, s, s, 12, 1, Theme.white(0.32f + 0.3f * hv), Theme.white(0.08f));
			c.icon(icons[i], px + s / 2, y + s / 2, 17 + 2 * hv, Col.mix(0xFFDCE8F9, 0xFFFFFFFF, hv));
			if (i == 1) badge(px + s - 3, y + 3);
			if (snowy) {
				if (over) dock[i].shake(MenuSnow.FIELD, px + 7, y, Math.min(dt * 12, 1));
				dock[i].draw(c, px + 7, y, 0xFAFFFFFF);
			}
			c.pop();
			if (hv > 0.02f) c.text(Face.BODY, names[i], x, y + 56, 10, Col.fade(0xFFD5E4F7, over ? hv : 0));
			c.popAlpha();
			if (active && clicked(px, y, s, s)) {
				tick(1);
				switch (i) {
					case 0 -> Game.open(Game.options(this));
					case 1 -> Game.open(new ClickGui(this).at("Advent", null));
					case 2 -> Game.open(new ClickGui(this));
					case 3 -> openMods();
					default -> minecraft.stop();
				}
			}
		}
	}

	private void badge(float x, float y) {
		int ready = 0;
		if (!Features.ADVENT.unlockAll) for (int d = 1; d <= Advent.lastDoor(LocalDate.now()); d++) if (!Features.ADVENT.wasOpened(d)) ready++;
		if (ready == 0) return;
		String s = String.valueOf(ready);
		float w = Math.max(14, Glyphs.width(Face.BOLD, s, 8.5f) + 8);
		c.glow(x - w / 2, y - 7, w, 14, 7, 9, Theme.glow(Theme.third, 0.6f));
		c.rect(x - w / 2, y - 7, w, 14, 7, Theme.third);
		c.centered(Face.BOLD, s, x, y, 8.5f, 0xFF0B1424);
	}

	/** Mod Menu is optional, so its screen is found by name. */
	private void openMods() {
		try {
			Method create = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi").getMethod("createModsScreen", Screen.class);
			Game.open((Screen) create.invoke(null, this));
		} catch (ReflectiveOperationException e) {
			dev.neko.frostfall.config.Config.LOG.warn("Could not open Mod Menu", e);
		}
	}

	private void corners() {
		c.pushAlpha(in(6) * 0.85f);
		String version = "Minecraft " + SharedConstants.getCurrentVersion().name() + "  /  Frostfall " + FabricLoader.getInstance().getModContainer("frostfall").orElseThrow().getMetadata().getVersion().getFriendlyString().split("\\+")[0];
		c.text(Face.BODY, version, 14, vh - 13, 8, 0xCCDCE8F9);
		c.centered(Face.BODY, "made by neko aka 3jjq", vw / 2, vh - 13, 8, 0xCCDCE8F9);
		c.right(Face.BODY, "Copyright Mojang AB. Do not distribute!", vw - 14, vh - 13, 8, 0xCCDCE8F9);
		c.popAlpha();
	}
}
