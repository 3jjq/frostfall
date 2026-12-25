package dev.neko.frostfall.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Config;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.config.Features.Widget;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs;
import dev.neko.frostfall.gfx.Glyphs.Face;
import dev.neko.frostfall.hud.Hud;
import net.minecraft.client.gui.screens.Screen;

/** Drag widgets around, scroll to resize, right click to hide. */
public final class HudEditor extends Ui {
	private static final float SNAP = 5;
	private final Screen parent;
	private float grabX, grabY, wheel;

	public HudEditor(Screen parent) {
		super("HUD editor");
		this.parent = parent;
	}

	@Override
	protected void scroll(float x, float y, float amount) {
		wheel += amount;
	}

	@Override
	protected boolean key(int key) {
		if (key != InputConstants.KEY_ESCAPE && key != InputConstants.KEY_RSHIFT) return false;
		onClose();
		return true;
	}

	@Override
	public void onClose() {
		Config.save();
		Game.open(parent);
	}

	@Override
	protected void frame() {
		if (minecraft.level == null) backdrop(0.35f);
		else c.rect(-2, -2, vw + 4, vh + 4, 0, Col.argb(0.38f, 0x050A16));
		// widgets live in GUI pixels, so leave the logical scale while handling them
		float unit = c.width / vw;
		c.push();
		c.scale(1 / unit);
		for (int i = 0; i < c.width; i += 20) c.rect(i, 0, 0.5f, c.height, 0, Theme.white(0.035f));
		for (int i = 0; i < c.height; i += 20) c.rect(0, i, c.width, 0.5f, 0, Theme.white(0.035f));
		for (Widget w : Features.WIDGETS) if (w.on()) edit(w);
		c.pop();

		float bw = 452, bx = (vw - bw) / 2, by = vh - 78;
		c.glow(bx, by, bw, 44, 14, 24, Col.argb(0.5f, 0));
		c.rect(bx, by, bw, 44, 14, Col.fade(Theme.base, 0.9f));
		c.outlineV(bx, by, bw, 44, 14, 0.8f, Theme.white(0.24f), Theme.white(0.06f));
		float x = bx + 8;
		for (Widget w : Features.WIDGETS) {
			float t = motion.to(w.id, w.on() || hover(x, by + 8, 28, 28));
			c.rect(x, by + 8, 28, 28, 9, Theme.white(0.05f + 0.05f * t));
			if (w.on()) c.gradientV(x, by + 8, 28, 28, 9, Theme.accent, Theme.second);
			c.icon(w.icon, x + 14, by + 22, 14, w.on() ? 0xFF0B1424 : Theme.MUTED);
			if (clicked(x, by + 8, 28, 28)) {
				w.enabled.on = !w.enabled.on;
				tick(w.on() ? 1.2f : 0.9f);
			}
			x += 33;
		}
		c.text(Face.BODY, "Drag to move, scroll to resize, right click to hide", x + 6, by + 22, 8.4f, Theme.MUTED);
		if (button("done", "Done", "check", bx + bw - 80, by + 9, 72, 26, true)) onClose();
		wheel = 0;
	}

	private void edit(Widget w) {
		float ww = Hud.width(w), wh = Hud.height(w), freeX = c.width - ww, freeY = c.height - wh, x = w.x.get() * freeX, y = w.y.get() * freeY;
		boolean over = hover(x, y, ww, wh), start = dragging == null;
		boolean moving = drag(w.id, x, y, ww, wh);
		if (moving) {
			if (start) {
				grabX = localX() - x;
				grabY = localY() - y;
			}
			x = snap(localX() - grabX, ww, c.width, true);
			y = snap(localY() - grabY, wh, c.height, false);
			w.x.set(x / freeX);
			w.y.set(y / freeY);
		}
		if (over && wheel != 0) {
			w.scale.set(w.scale.get() + Math.signum(wheel) * 0.05f);
			w.x.set(x / Math.max(1, c.width - Hud.width(w)));
			w.y.set(y / Math.max(1, c.height - Hud.height(w)));
		}
		Hud.widget(c, w, dt);
		float t = motion.to(w.id + "/edit", moving || over);
		ww = Hud.width(w);
		wh = Hud.height(w);
		x = w.x.get() * (c.width - ww);
		y = w.y.get() * (c.height - wh);
		c.glow(x - 2, y - 2, ww + 4, wh + 4, 10, 10, Theme.glow(Theme.accent, 0.4f * t));
		c.outline(x - 2, y - 2, ww + 4, wh + 4, 10, 1, Col.mix(Theme.white(0.3f), Theme.accent, t));
		if (t > 0.05f) {
			String label = w.name + "  " + w.scale.label();
			float lw = Glyphs.width(Face.BOLD, label, 7) + 10, ly = y > 18 ? y - 16 : y + wh + 5, lx = Math.clamp(x, 0, Math.max(0, c.width - lw));
			c.rect(lx, ly, lw, 12, 6, Col.fade(Theme.accent, t));
			c.text(Face.BOLD, label, lx + 5, ly + 6, 7, Col.fade(0xFF0B1424, t));
		}
		if (clicked(x, y, ww, wh, 1)) w.enabled.on = false;
	}

	/** Sticks to the edges and the middle and shows a guide line while it does. */
	private float snap(float v, float size, float space, boolean horizontal) {
		float[] targets = {4, (space - size) / 2, space - size - 4};
		float[] lines = {4, space / 2, space - 4};
		for (int i = 0; i < 3; i++) if (Math.abs(v - targets[i]) < SNAP) {
			int color = Theme.glow(Theme.third, 0.8f);
			if (horizontal) c.rect(lines[i] - 0.4f, 0, 0.8f, c.height, 0, color);
			else c.rect(0, lines[i] - 0.4f, c.width, 0.8f, 0, color);
			return targets[i];
		}
		return Math.clamp(v, 0, space - size);
	}
}
