package dev.neko.frostfall.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.neko.frostfall.audio.Sounds;
import dev.neko.frostfall.config.Advent;
import dev.neko.frostfall.config.Config;
import dev.neko.frostfall.config.Feature;
import dev.neko.frostfall.config.Feature.Category;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.config.Preset;
import dev.neko.frostfall.config.Setting;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs.Face;
import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.hud.Hud;
import dev.neko.frostfall.menu.Pile;
import dev.neko.frostfall.menu.SnowField;
import java.time.LocalDate;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** The settings window (Right Shift). */
public final class ClickGui extends Controls {
	private static final float W = 820, H = 474, SIDE = 158, TOP = 54, PAD = 16, DETAIL = 246;
	private static final String[] PAGES = {"Home", "Menus", "World", "Cosmetics", "HUD", "Festive", "Sound", "Client", "Advent"};
	private static final String[] ICONS = {"home", "menu", "world", "hat", "hud", "sword", "note", "gear", "gift"};
	private static final int HOME = 0, COSMETICS = 3, ADVENT = 8;
	/** Remembered between openings. */
	private static int page = HOME;
	private static Feature selected;
	private static float winX, winY;

	private final Screen parent;
	private final Pile pile = new Pile();
	private final SnowField snow = new SnowField();
	private String search = "";
	private boolean typing, closing;
	private float wheel, grabX, grabY, pageAge, detailAge;
	private Preset activePreset;
	private boolean presetKnown;
	private int openingDoor;
	private float doorAge;

	public ClickGui(Screen parent) {
		super("Frostfall settings");
		this.parent = parent;
	}

	/** Opens a page by name; used by the main menu and the automatic tour. */
	public ClickGui at(String name, Feature feature) {
		for (int i = 0; i < PAGES.length; i++) if (PAGES[i].equals(name)) page = i;
		selected = feature;
		return this;
	}

	public ClickGui find(String text) {
		search = text;
		return this;
	}

	@Override
	protected float unitScale() {
		return Features.INTERFACE.scale.get();
	}

	@Override
	protected void scroll(float x, float y, float amount) {
		wheel += amount;
	}

	@Override
	protected void type(String text) {
		if (text.chars().allMatch(ch -> ch >= 32 && ch < 127) && search.length() < 24) {
			search += text;
			pageAge = 0;
		}
		typing = true;
	}

	@Override
	protected boolean key(int key) {
		if (key == InputConstants.KEY_BACKSPACE && !search.isEmpty()) search = search.substring(0, search.length() - 1);
		else if (key == InputConstants.KEY_ESCAPE && !search.isEmpty()) search = "";
		else if (key == InputConstants.KEY_RSHIFT || key == InputConstants.KEY_ESCAPE) onClose();
		else return false;
		return true;
	}

	@Override
	public void onClose() {
		if (!closing) Sounds.ui("ui.close", 1);
		closing = true;
	}

	@Override
	public void removed() {
		Config.save();
	}

	@Override
	protected void frame() {
		float open = motion.to("open", closing ? 0 : 1, closing ? 20 : 11, 0);
		if (closing && open < 0.03f) {
			Game.open(parent);
			return;
		}
		boolean world = minecraft.level != null;
		if (!world) backdrop(0.25f * open);
		else c.gradientV(-2, -2, vw + 4, vh + 4, 0, Col.argb(0.30f * open, 0x060B18), Col.argb(0.55f * open, 0x060B18));
		tip = "";
		changed = false;
		pageAge += dt * Features.INTERFACE.motion.get();
		detailAge += dt * Features.INTERFACE.motion.get();

		float w = W, h = Math.min(H, vh - 24), maxX = Math.max(0, (vw - w) / 2), maxY = Math.max(0, (vh - h) / 2);
		winX = Math.clamp(winX, -maxX, maxX);
		winY = Math.clamp(winY, -maxY, maxY);
		float x = (vw - w) / 2 + winX, y = (vh - h) / 2 + winY + (1 - open) * 26;

		var edges = List.of(new SnowField.Edge(x + 11, y, w - 22, pile));
		boolean snowy = Features.INTERFACE.snow.on && Features.MENU_SNOW.on();
		if (snowy) {
			pile.grow(w - 22, 9, dt);
			snow.update(dt, vw, vh, mx, my, edges);
			c.pushAlpha(open);
			snow.draw(c, 0, 0.66f);
			c.popAlpha();
		}

		c.push();
		c.translate(vw / 2, vh / 2);
		c.scale(0.965f + 0.035f * Motion.outBack(open));
		c.translate(-vw / 2, -vh / 2);
		c.pushAlpha(open);
		window(x, y, w, h, world);
		if (snowy) {
			pile.draw(c, x + 11, y, 0xFAFFFFFF);
			snow.drawPowder(c);
		}
		c.popAlpha();
		c.pop();
		if (snowy) {
			c.pushAlpha(open * 0.6f);
			snow.draw(c, 0.66f, 1.1f);
			c.popAlpha();
		}
		if (changed) presetKnown = false;
		wheel = 0;
	}

	private void window(float x, float y, float w, float h, boolean world) {
		float r = 18;
		c.glow(x, y + 8, w, h, r, 60, Col.argb(0.55f, 0x02040A));
		float pulse = 0.5f + 0.5f * (float) Math.sin(time * 0.9f);
		c.glow(x, y, w, h, r, 34, Theme.glow(Theme.accent, 0.13f + 0.05f * pulse), Theme.glow(Theme.second, 0.18f - 0.05f * pulse));
		float blur = Features.INTERFACE.blur.get();
		if (world && blur > 0) c.glass(x, y, w, h, r, blur, Col.fade(Theme.base, 0.78f), 1);
		else c.rect(x, y, w, h, r, Col.fade(Theme.base, world ? 0.95f : 0.88f));
		c.gradientV(x, y, w, h, r, Theme.white(0.05f), Theme.white(0));
		c.disc(x + SIDE * 0.5f, y + 60, 130, 1.8f, Theme.glow(Theme.accent, 0.10f));
		c.outlineV(x, y, w, h, r, 1, Theme.white(0.26f), Theme.white(0.06f));

		sidebar(x, y, h);
		header(x + SIDE, y, w - SIDE);
		float cx = x + SIDE + PAD, cy = y + TOP, cw = w - SIDE - PAD * 2, ch = h - TOP - 26;
		float in = Motion.outCubic(pageAge * 3.4f);
		c.pushAlpha(in);
		c.push();
		c.translate(0, (1 - in) * 12);
		if (!search.isEmpty()) features(Features.ALL.stream().filter(this::matches).toList(), cx, cy, cw, ch);
		else if (page == HOME) home(cx, cy, cw, ch);
		else if (page == ADVENT) advent(cx, cy, cw, ch);
		else features(Features.in(Category.values()[page - 1]), cx, cy, cw, ch);
		c.pop();
		c.popAlpha();

		String line = tip.isEmpty() ? "Left click: switch and select    Right click a setting: back to default" : tip;
		c.text(Face.BODY, line, x + SIDE + PAD, y + h - 13, 8, tip.isEmpty() ? Theme.FAINT : Theme.MUTED);
		if (drag("window", x, y, w, TOP)) {
			if (grabX != 0 || grabY != 0) {
				float dx = mx - grabX, dy = my - grabY;
				winX += dx;
				winY += dy;
				if (Math.abs(dx) + Math.abs(dy) > 3) pile.shake(snow, x + 11, y, Math.min(dt * 9, 1));
			}
			grabX = mx;
			grabY = my;
		} else grabX = grabY = 0;
		if (clicked(x, y, w, h)) typing = false;
		else if (!hover(x, y, w, h)) swallow();
	}

	// ------------------------------------------------------------------ frame around the pages

	private void sidebar(float x, float y, float h) {
		c.rect(x + SIDE, y + 14, 1, h - 28, 0, Theme.white(0.06f));
		float lx = x + 27, ly = y + 31;
		c.iconGlow("flake", lx, ly, 25, Features.INTERFACE.glow.get() * 0.8f, Theme.accent);
		c.push();
		c.translate(lx, ly);
		c.rotate(time * 0.25f);
		c.icon("flake", 0, 0, 19, 0xFFF4FAFF);
		c.pop();
		c.text(Face.DISPLAY, "Frostfall", x + 43, ly, 13.5f, 0xFFFFFFFF, Col.mix(0xFFFFFFFF, Theme.accent, 0.55f));

		float ny = y + 60, step = 29;
		float at = motion.to("nav", page, 16, page);
		if (search.isEmpty()) {
			float py = ny + at * step;
			c.glow(x + 12, py, SIDE - 24, 25, 9, 13, Theme.glow(Theme.accent, 0.24f));
			c.gradient(x + 12, py, SIDE - 24, 25, 9, Col.fade(Theme.accent, 0.30f), Col.fade(Theme.second, 0.10f));
			c.outline(x + 12, py, SIDE - 24, 25, 9, 0.8f, Col.fade(Theme.accent, 0.38f));
			c.rect(x + 12, py + 7, 2.4f, 11, 1.2f, Theme.accent);
		}
		int ready = readyDoors();
		for (int i = 0; i < PAGES.length; i++) {
			float iy = ny + i * step;
			boolean current = i == page && search.isEmpty();
			float t = motion.to("nav" + i, current || hover(x + 12, iy, SIDE - 24, 25));
			int ink = Col.mix(0xFF8494B2, 0xFFFFFFFF, t);
			c.icon(ICONS[i], x + 28, iy + 12.5f, 12.5f, current ? Theme.accent : ink);
			c.text(current ? Face.BOLD : Face.BODY, PAGES[i], x + 42 + 1.5f * t, iy + 12.5f, 10, ink);
			if (i == ADVENT && ready > 0) {
				c.glow(x + SIDE - 33, iy + 6.5f, 14, 12, 6, 8, Theme.glow(Theme.third, 0.5f));
				c.rect(x + SIDE - 33, iy + 6.5f, 14, 12, 6, Theme.third);
				c.centered(Face.BOLD, String.valueOf(ready), x + SIDE - 26, iy + 12.5f, 7.5f, 0xFF0B1424);
			}
			if (clicked(x + 12, iy, SIDE - 24, 25)) {
				if (i != page || !search.isEmpty()) {
					page = i;
					selected = null;
					picker = null;
					pageAge = detailAge = 0;
					search = "";
					motion.set("list/target", 0);
					motion.set("list/at", 0);
				}
				tick(1);
			}
		}

		float by = y + h - 82;
		if (button("editor", "HUD Editor", "move", x + 12, by, SIDE - 24, 24, false)) Game.open(new HudEditor(this));
		float uy = y + h - 48;
		c.rect(x + 12, uy, SIDE - 24, 34, 10, Theme.white(0.045f));
		c.gradientV(x + 18, uy + 6, 22, 22, 7, Theme.accent, Theme.second);
		String name = minecraft.getUser().getName();
		c.centered(Face.BOLD, name.substring(0, 1).toUpperCase(), x + 29, uy + 17, 12, 0xFF0B1424);
		c.text(Face.BOLD, Canvas.fit(Face.BOLD, name, 9, SIDE - 74), x + 47, uy + 12.5f, 9, Theme.TEXT);
		c.text(Face.BODY, "made by neko aka 3jjq", x + 47, uy + 23, 6.6f, Theme.FAINT);
	}

	private static int readyDoors() {
		if (Features.ADVENT.unlockAll) return 0;
		int n = 0;
		for (int d = 1; d <= Advent.lastDoor(LocalDate.now()); d++) if (!Features.ADVENT.wasOpened(d)) n++;
		return n;
	}

	private void header(float x, float y, float w) {
		c.text(Face.DISPLAY, search.isEmpty() ? PAGES[page] : "Search", x + PAD, y + 29, 17, 0xFFFFFFFF);
		float sw = 176, sx = x + w - PAD - 26 - sw, sy = y + 17;
		boolean over = hover(sx, sy, sw, 23);
		float t = motion.to("search", typing || !search.isEmpty() || over);
		card(sx, sy, sw, 23, 9, t);
		c.icon("search", sx + 14, sy + 11.5f, 10.5f, Col.mix(Theme.FAINT, Theme.accent, t));
		boolean blink = typing && time % 1 < 0.55f;
		if (search.isEmpty() && !typing) c.text(Face.BODY, "Type to search", sx + 26, sy + 11.5f, 9, Theme.FAINT);
		else c.text(Face.BODY, search + (blink ? "|" : ""), sx + 26, sy + 11.5f, 9, Theme.TEXT);
		if (!search.isEmpty()) {
			c.icon("close", sx + sw - 13, sy + 11.5f, 8, Theme.MUTED);
			if (clicked(sx + sw - 22, sy, 22, 23)) search = "";
		}
		if (clicked(sx, sy, sw, 23)) typing = true;
		float bx = x + w - PAD - 18, hv = motion.to("close", hover(bx - 3, sy, 24, 23));
		c.icon("close", bx + 9, sy + 11.5f, 11, Col.mix(Theme.MUTED, 0xFFFF7D8C, hv));
		if (clicked(bx - 3, sy, 24, 23)) onClose();
	}

	private boolean matches(Feature f) {
		if (f == Features.ADVENT) return false;
		String q = search.toLowerCase().strip();
		if ((f.name + " " + f.description + " " + f.category.title).toLowerCase().contains(q)) return true;
		for (Setting s : f.settings) if (s.name.toLowerCase().contains(q)) return true;
		return false;
	}

	// ------------------------------------------------------------------ feature pages

	private void features(List<Feature> list, float x, float y, float w, float h) {
		if (list.isEmpty()) {
			c.icon("search", x + w / 2, y + h / 2 - 24, 30, Theme.FAINT);
			c.centered(Face.BOLD, "Nothing found for \"" + search + "\"", x + w / 2, y + h / 2 + 6, 11, Theme.MUTED);
			return;
		}
		if (selected == null || !list.contains(selected)) {
			selected = list.getFirst();
			detailAge = 0;
		}
		boolean preview = page == COSMETICS && search.isEmpty();
		float lw = w - DETAIL - 12, cw = preview ? lw : (lw - 8) / 2, ch = 62, gap = 8;
		int cols = preview ? 1 : 2;
		if (preview) {
			ch = 44;
			gap = 6;
		}
		float content = (float) Math.ceil(list.size() / (float) cols) * (ch + gap) + 6;
		float listH = preview ? Math.min(content, h) : h;
		float off = scroller("list", x, y, lw, listH, content, wheel);
		c.clip(x - 10, y - 4, lw + 16, listH + 4);
		for (int i = 0; i < list.size(); i++) {
			float t = Motion.outCubic(pageAge * 3.2f - i * 0.10f);
			c.pushAlpha(t);
			feature(list.get(i), x + i % cols * (cw + gap), y + i / cols * (ch + gap) - off + (1 - t) * 10, cw, ch, preview);
			c.popAlpha();
		}
		c.unclip();
		if (preview) stage(x, y + listH, lw, h - listH);
		detail(selected, x + lw + 12, y, DETAIL, h);
	}

	private void feature(Feature f, float x, float y, float w, float h, boolean slim) {
		boolean over = hover(x, y, w, h), sel = f == selected;
		float t = motion.to(f.id + "/card", over || sel), on = motion.to(f.id + "/on", f.on() || !f.switchable);
		card(x, y, w, h, 12, t);
		if (sel) c.outline(x, y, w, h, 12, 1, Col.fade(Theme.accent, 0.75f));
		float s = slim ? 26 : 28, ix = x + 9, iy = slim ? y + (h - s) / 2 : y + 9;
		if (on > 0.02f) c.glow(ix, iy, s, s, 9, 10, Theme.glow(Theme.accent, 0.26f * on));
		c.rect(ix, iy, s, s, 9, Theme.white(0.07f));
		c.gradientV(ix, iy, s, s, 9, Col.fade(Theme.accent, 0.95f * on), Col.fade(Theme.second, 0.95f * on));
		c.icon(f.icon, ix + s / 2, iy + s / 2, 14.5f, Col.mix(0xFF8D9CB8, 0xFF0B1424, on));
		float tx = ix + s + 9, tw = w - (tx - x) - 8;
		if (slim) {
			c.text(Face.BOLD, f.name, tx, y + 16, 10.5f, Theme.TEXT);
			c.text(Face.BODY, fit(f.description, 8, tw - 34), tx, y + 29, 8, Theme.MUTED);
		} else {
			c.text(Face.BOLD, Canvas.fit(Face.BOLD, f.name, 10.2f, tw - 32), tx, iy + s / 2, 10.2f, Theme.TEXT);
			c.text(Face.BODY, fit(f.description, 7.8f, w - 18), x + 10, y + h - 13, 7.8f, Theme.MUTED);
		}
		float sy = slim ? y + h / 2 - 7 : iy + s / 2 - 7;
		if (f.switchable) toggle(f.id, x + w - 36, sy, 1, f.on());
		else c.icon("right", x + w - 18, sy + 7, 10, Theme.MUTED);
		if (f.switchable && clicked(x + w - 42, sy - 5, 38, 24)) {
			f.enabled.on = !f.enabled.on;
			changed = true;
			select(f);
			tick(f.on() ? 1.3f : 0.9f);
		} else if (clicked(x, y, w, h) || clicked(x, y, w, h, 1)) {
			select(f);
			tick(1.05f);
		}
	}

	private void select(Feature f) {
		if (selected != f) {
			selected = f;
			picker = null;
			detailAge = 0;
			motion.set("detail/target", 0);
			motion.set("detail/at", 0);
		}
	}

	private void detail(Feature f, float x, float y, float w, float h) {
		c.rect(x, y, w, h, 14, Col.argb(0.20f, 0x000000));
		c.outlineV(x, y, w, h, 14, 0.8f, Theme.white(0.10f), Theme.white(0.03f));
		float in = Motion.outCubic(detailAge * 4);
		c.pushAlpha(in);
		c.push();
		c.translate((1 - in) * 10, 0);
		c.iconGlow(f.icon, x + 22, y + 23, 20, Features.INTERFACE.glow.get() * 0.7f, Theme.accent);
		c.icon(f.icon, x + 22, y + 23, 15, 0xFFFFFFFF);
		c.text(Face.BOLD, f.name, x + 38, y + 23, 12, Theme.TEXT);
		if (f.switchable) {
			toggle(f.id + "/detail", x + w - 40, y + 16, 1, f.on());
			if (clicked(x + w - 46, y + 11, 38, 24)) {
				f.enabled.on = !f.enabled.on;
				changed = true;
				tick(f.on() ? 1.3f : 0.9f);
			}
		}
		c.rect(x + 14, y + 42, w - 28, 0.8f, 0, Theme.white(0.08f));

		float top = y + 48, area = h - 48 - 36;
		float off = scroller("detail", x, top, w - 7, area, contentHeight, wheel);
		c.clip(x + 2, top, w - 4, area);
		float cy = top - off + 4, start = cy;
		for (Setting s : f.settings) {
			if (!s.visible.getAsBoolean()) continue;
			cy += setting(f, s, x + 16, cy, w - 32) + 3;
		}
		contentHeight = cy - start + 8;
		c.unclip();
		if (button("reset", "Reset", "reset", x + w - 78, y + h - 30, 66, 21, false)) {
			f.reset();
			changed = true;
		}
		if (f instanceof Features.Widget && button("place", "Move on screen", "move", x + 12, y + h - 30, 112, 21, false)) Game.open(new HudEditor(this));
		c.pop();
		c.popAlpha();
	}

	private float contentHeight = 1;

	/** The player on a small snowy stage. */
	private void stage(float x, float y, float w, float h) {
		c.rect(x, y, w, h, 14, Col.argb(0.22f, 0x000000));
		c.disc(x + w / 2, y + h * 0.55f, h * 0.62f, 1.6f, Theme.glow(Theme.accent, 0.22f));
		c.outlineV(x, y, w, h, 14, 0.8f, Theme.white(0.10f), Theme.white(0.03f));
		c.push();
		c.translate(x + w / 2, y + h - 18);
		c.scale(1, 0.24f);
		c.disc(0, 0, 74, 0.8f, 0x99E6F4FF);
		c.ring(0, 0, 58, 1.6f, 1, Theme.glow(Theme.accent, 0.8f));
		c.pop();
		if (minecraft.player == null) {
			c.centered(Face.BODY, "Join a world to see your cosmetics", x + w / 2, y + h / 2, 9, Theme.MUTED);
			return;
		}
		var m = c.toScreen(localX(), localY());
		player(c, x + 4, y + 4, w - 8, h - 20, h * 0.40f, m.x, m.y);
		c.text(Face.BODY, "Only you can see these", x + 12, y + 12, 7.4f, Theme.FAINT);
	}

	// ------------------------------------------------------------------ home

	private void home(float x, float y, float w, float h) {
		float bh = 140;
		var m = Features.MAIN_MENU;
		c.glow(x, y, w, bh, 14, 18, Theme.glow(Theme.second, 0.22f));
		c.sky(x, y, w, bh, 14, m.scene.get(), m.detail.on, time + 40, Math.clamp((mx / vw - 0.5f) * 1.6f, -1, 1), Math.clamp((my / vh - 0.5f) * 1.6f, -1, 1), 1, 1);
		c.gradient(x, y, w * 0.7f, bh, 14, Col.argb(0.62f, 0x060C1A), Col.argb(0, 0x060C1A));
		c.outlineV(x, y, w, bh, 14, 1, Theme.white(0.3f), Theme.white(0.08f));
		int days = Hud.daysLeft(LocalDate.now());
		String big = days == 0 ? "Merry Christmas" : days + (days == 1 ? " day" : " days") + " to go";
		c.textGlow(Face.DISPLAY, big, x + 18, y + 44, 20, 0.5f * Features.INTERFACE.glow.get(), Theme.accent, Theme.second);
		c.text(Face.DISPLAY, big, x + 18, y + 44, 20, 0xFFFFFFFF);
		long on = Features.ALL.stream().filter(f -> f.switchable && f.on()).count(), all = Features.ALL.stream().filter(f -> f.switchable).count();
		c.text(Face.BODY, on + " of " + all + " features on, " + (Features.ADVENT.unlockAll ? "every door unlocked" : Features.ADVENT.count() + " of 24 doors open"), x + 18, y + 66, 9.4f, 0xFFD3E2F6);
		int ready = readyDoors();
		if (button("doors", ready > 0 ? "Open " + ready + (ready == 1 ? " door" : " doors") : "Advent calendar", "gift", x + 18, y + 92, 122, 26, true)) {
			page = ADVENT;
			pageAge = 0;
		}

		float py = y + bh + 22;
		c.text(Face.BOLD, "Presets", x, py, 11, Theme.TEXT);
		c.text(Face.BODY, "How much snow your computer has to move", x + 50, py + 0.5f, 8.4f, Theme.FAINT);
		if (!presetKnown) {
			activePreset = null;
			for (Preset p : Preset.values()) if (p.active()) activePreset = p;
			presetKnown = true;
		}
		float pw = (w - 24) / 4, pyy = py + 13;
		for (Preset p : Preset.values()) {
			float px = x + p.ordinal() * (pw + 8);
			boolean cur = p == activePreset;
			float t = motion.to("preset" + p, cur || hover(px, pyy, pw, 64));
			card(px, pyy, pw, 64, 12, t);
			if (cur) c.outline(px, pyy, pw, 64, 12, 1, Col.fade(Theme.accent, 0.8f));
			c.icon(p.icon, px + 19, pyy + 20, 15, Col.mix(Theme.MUTED, Theme.accent, t));
			c.text(Face.BOLD, p.title, px + 34, pyy + 20, 10.6f, Theme.TEXT);
			c.text(Face.BODY, p.hint, px + 12, pyy + 44, 7.8f, Theme.MUTED);
			if (clicked(px, pyy, pw, 64)) {
				p.apply();
				changed = true;
				tick(1.2f);
			}
		}

		float ty = pyy + 88;
		c.text(Face.BOLD, "Themes", x, ty, 11, Theme.TEXT);
		var pick = Features.INTERFACE.theme;
		float tw = (w - 40) / 6;
		for (Theme th : Theme.values()) {
			int i = th.ordinal();
			float tx = x + i * (tw + 8), tyy = ty + 13;
			boolean cur = pick.get() == i, open = pick.unlocked(i);
			float t = motion.to("theme" + i, cur || hover(tx, tyy, tw, 72));
			c.glow(tx, tyy, tw, 72, 12, 12, Theme.glow(th.color(0), 0.32f * t));
			c.rect(tx, tyy, tw, 72, 12, th.color(3));
			c.disc(tx + tw * 0.3f, tyy + 27, 32, 1.5f, Col.fade(th.color(0), 0.65f));
			c.disc(tx + tw * 0.72f, tyy + 29, 32, 1.5f, Col.fade(th.color(1), 0.6f));
			c.outline(tx, tyy, tw, 72, 12, cur ? 1.4f : 0.8f, cur ? th.color(0) : Theme.white(0.14f + 0.14f * t));
			if (!open) c.icon("lock", tx + tw / 2, tyy + 27, 13, 0xCCFFFFFF);
			else if (cur) c.icon("check", tx + tw / 2, tyy + 27, 13, 0xFFFFFFFF);
			c.centered(Face.BODY, pick.options[i], tx + tw / 2, tyy + 58, 8.2f, Theme.TEXT);
			if (hover(tx, tyy, tw, 72) && !open) tip = "Waits behind door " + pick.doors[i] + " of the advent calendar";
			if (clicked(tx, tyy, tw, 72)) {
				if (open) pick.set(i);
				tick(open ? 1.2f : 0.7f);
			}
		}
	}

	// ------------------------------------------------------------------ advent calendar

	private void advent(float x, float y, float w, float h) {
		Advent a = Features.ADVENT;
		int today = Advent.lastDoor(LocalDate.now());
		c.text(Face.BODY, a.unlockAll ? "Everything is unlocked" : today == 0 ? "The doors open on 1 December" : a.count() + " of 24 doors open", x, y + 8, 9.6f, Theme.MUTED);
		c.right(Face.BODY, "Unlock all", x + w - 34, y + 8, 9.6f, Theme.TEXT);
		toggle("unlock", x + w - 26, y + 1, 1, a.unlockAll);
		if (clicked(x + w - 90, y - 3, 90, 22)) {
			a.unlockAll = !a.unlockAll;
			changed = true;
			tick(1.2f);
		}
		int cols = 8;
		float gap = 8, dw = (w - gap * (cols - 1)) / cols, dy = y + 24, dh = (h - 24 - 74 - gap * 2) / 3;
		int hovered = 0;
		doorAge += dt;
		for (int d = 1; d <= Advent.DOORS; d++) {
			// doors are shuffled like on a real calendar
			int slot = (d * 7 + 3) % 24;
			float px = x + slot % cols * (dw + gap), py = dy + slot / cols * (dh + gap);
			float t = Motion.outCubic(pageAge * 3 - slot * 0.05f);
			c.pushAlpha(t);
			if (door(d, px, py + (1 - t) * 10, dw, dh)) hovered = d;
			c.popAlpha();
		}
		float by = y + h - 66;
		card(x, by, w, 66, 14, 0);
		int show = hovered != 0 ? hovered : openingDoor != 0 ? openingDoor : Math.max(1, today);
		boolean open = a.isOpen(show);
		Advent.Reward r = a.reward(show);
		c.glow(x + 14, by + 13, 40, 40, 12, 12, Theme.glow(open ? Theme.accent : Theme.second, 0.3f));
		c.gradientV(x + 14, by + 13, 40, 40, 12, open ? Theme.accent : Theme.white(0.12f), open ? Theme.second : Theme.white(0.05f));
		c.icon(open ? r.feature().icon : a.canOpen(show) ? "gift" : "lock", x + 34, by + 33, 20, open ? 0xFF0B1424 : Theme.MUTED);
		c.text(Face.BOLD, open ? r.name() : "Door " + show, x + 68, by + 25, 13, Theme.TEXT);
		String text = open ? r.feature().name + " / " + r.pick().name + " is ready to use" : a.canOpen(show) ? "Click the door to see what is inside" : "Opens on " + show + " December";
		c.text(Face.BODY, text, x + 68, by + 43, 9, Theme.MUTED);
		if (open) {
			boolean active = r.pick().get() == r.option();
			if (button("use", active ? "In use" : "Use it", active ? "check" : null, x + w - 100, by + 20, 86, 26, !active) && !active) {
				r.pick().set(r.option());
				if (r.feature().switchable) r.feature().enabled.on = true;
				changed = true;
			}
		}
	}

	private boolean door(int d, float x, float y, float w, float h) {
		Advent a = Features.ADVENT;
		boolean open = a.isOpen(d), can = a.canOpen(d), over = hover(x, y, w, h);
		float hv = motion.to("door" + d, over), swing = motion.to("door" + d + "/open", open ? 1 : 0, 5, open ? 1 : 0);
		int tone = d % 3 == 0 ? Theme.third : d % 3 == 1 ? Theme.accent : Theme.second;
		// inside
		c.glow(x, y, w, h, 10, 12, Theme.glow(tone, (0.10f + 0.25f * hv) * (open || can ? 1 : 0.2f)));
		c.rect(x, y, w, h, 10, Col.argb(0.45f, 0x02050C));
		c.outline(x, y, w, h, 10, 0.8f, Theme.white(0.10f + 0.15f * hv));
		if (swing > 0.02f) {
			Advent.Reward r = a.reward(d);
			c.disc(x + w / 2, y + h * 0.42f, h * 0.55f, 1.4f, Theme.glow(tone, 0.4f * swing));
			c.icon(r.feature().icon, x + w / 2, y + h * 0.40f, 21 + 3 * hv, Col.fade(0xFFFFFFFF, swing));
			c.centered(Face.BODY, fit(r.name(), 7.6f, w - 8), x + w / 2, y + h - 13, 7.6f, Col.fade(0xFFD7E3F5, swing));
		}
		// the door itself folds to the left
		float width = w * (1 - swing);
		if (width > 1.5f) {
			float shade = 1 - 0.5f * swing, dim = can ? 1 : 0.45f;
			c.push();
			c.translate(x, y);
			c.scale(1 - swing, 1);
			c.gradientV(0, 0, w, h, 10, Col.mix(Theme.base, tone, (0.34f + 0.16f * hv) * dim * shade), Col.mix(Theme.base, tone, 0.14f * dim * shade));
			c.outlineV(0, 0, w, h, 10, 0.9f, Theme.white(0.30f * dim + 0.2f * hv), Theme.white(0.06f));
			c.centered(Face.DISPLAY, String.valueOf(d), w / 2, h * 0.45f, 18, Theme.white(can ? 1 : 0.35f));
			c.icon(can ? "gift" : "lock", w / 2, h - 16, 10, Theme.white(can ? 0.75f : 0.25f));
			c.circle(w - 8, h / 2, 1.8f, Theme.white(0.6f * dim));
			c.pop();
		}
		if (openingDoor == d && doorAge < 0.9f) burst(x + w / 2, y + h / 2, doorAge / 0.9f, tone);
		if (over && clicked(x, y, w, h)) {
			if (!open && can) {
				a.open(d);
				openingDoor = d;
				doorAge = 0;
				Sounds.ui("ui.door", 1);
				Config.save();
			} else if (!open) tick(0.7f);
		}
		return over;
	}

	private void burst(float x, float y, float t, int color) {
		float ease = Motion.outCubic(t);
		c.ring(x, y, 10 + 60 * ease, 3 * (1 - t), 1, Col.fade(color, 1 - t));
		for (int i = 0; i < 16; i++) {
			float a = i * 0.3927f + i % 3 * 0.2f, d = (22 + i % 4 * 14) * ease;
			c.flake(x + (float) Math.cos(a) * d, y + (float) Math.sin(a) * d + 26 * t * t, 4 + i % 3 * 2, a + t * 3, i / 16f, i % 2, Col.fade(i % 2 == 0 ? 0xFFFFFFFF : color, 1 - t));
		}
	}
}
