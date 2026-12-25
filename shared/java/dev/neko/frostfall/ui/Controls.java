package dev.neko.frostfall.ui;

import dev.neko.frostfall.config.Feature;
import dev.neko.frostfall.config.Setting;
import dev.neko.frostfall.config.Setting.Pick;
import dev.neko.frostfall.config.Setting.Slider;
import dev.neko.frostfall.config.Setting.Tint;
import dev.neko.frostfall.config.Setting.Toggle;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs;
import dev.neko.frostfall.gfx.Glyphs.Face;

/** The controls for single settings; every method returns the height it used. */
abstract class Controls extends Ui {
	private static final int[] SWATCHES = {0xFFFFFF, 0xBFE8FF, 0x6FD3FF, 0x5B7CFF, 0xB28CFF, 0xFF8FD8, 0xD42A36, 0xFFB061, 0xFFE08A, 0x4DF0B0, 0x3E8F56, 0x20283C};
	/** The color setting whose picker is open. */
	protected Tint picker;
	private float[] hsv = new float[3];
	/** Shown at the bottom of the window. */
	protected String tip = "";
	/** Set when a value was changed in this frame. */
	protected boolean changed;

	Controls(String title) {
		super(title);
	}

	protected float setting(Feature f, Setting s, float x, float y, float w) {
		if (hover(x, y, w, 20) && !s.hint.isEmpty()) tip = s.hint;
		return switch (s) {
			case Toggle t -> toggleRow(f, t, x, y, w);
			case Slider v -> sliderRow(f, v, x, y, w);
			case Pick p -> pickRow(f, p, x, y, w);
			case Tint t -> tintRow(f, t, x, y, w);
		};
	}

	private void label(Setting s, float x, float y, float w) {
		c.text(Face.BODY, s.name, x, y, 9.2f, 0xFFD5DFF0);
		// a small dot marks changed values, a right click brings the default back
		if (!s.isDefault()) c.circle(x + Glyphs.width(Face.BODY, s.name, 9.2f) + 6, y, 1.6f, Theme.accent);
		if (clicked(x, y - 10, w, 20, 1)) {
			s.reset();
			changed = true;
			tick(0.8f);
		}
	}

	private float toggleRow(Feature f, Toggle t, float x, float y, float w) {
		label(t, x, y + 11, w);
		toggle(f.id + t.id, x + w - 26, y + 4, 1, t.on);
		if (clicked(x, y, w, 22)) {
			t.on = !t.on;
			changed = true;
			tick(t.on ? 1.25f : 0.95f);
		}
		return 24;
	}

	private float sliderRow(Feature f, Slider s, float x, float y, float w) {
		label(s, x, y + 9, w - 50);
		c.right(Face.BOLD, s.label(), x + w, y + 9, 8.8f, Theme.TEXT);
		String key = f.id + "." + s.id;
		boolean active = drag(key, x - 4, y + 15, w + 8, 14);
		float hover = motion.to(key + "/hover", active || hover(x - 4, y + 15, w + 8, 14));
		if (active) {
			float before = s.get();
			s.set(s.min + (s.max - s.min) * Math.clamp((localX() - x) / w, 0, 1));
			if (before != s.get()) changed = true;
		}
		float t = motion.to(key + "/value", s.fraction(), 26, s.fraction()), ty = y + 20, fill = Math.max(w * t, 4);
		c.rect(x, ty, w, 4, 2, Theme.white(0.10f));
		c.glow(x, ty, fill, 4, 2, 7, Theme.glow(Theme.accent, 0.22f + 0.2f * hover), Theme.glow(Theme.second, 0.22f + 0.2f * hover));
		c.gradient(x, ty, fill, 4, 2, Theme.accent, Theme.second);
		float r = 4.6f + 1.4f * hover;
		c.glow(x + w * t - r, ty + 2 - r, r * 2, r * 2, r, 8, Theme.glow(Theme.second, 0.55f));
		c.circle(x + w * t, ty + 2, r, 0xFFFAFDFF);
		c.circle(x + w * t, ty + 2, r * 0.45f, Theme.second);
		return 33;
	}

	private float pickRow(Feature f, Pick p, float x, float y, float w) {
		label(p, x, y + 9, w);
		float cx = x, cy = y + 19, h = 17;
		for (int i = 0; i < p.options.length; i++) {
			boolean open = p.unlocked(i);
			String name = p.options[i];
			float cw = Glyphs.width(Face.BODY, name, 8.6f) + (open ? 16 : 27);
			if (cx + cw > x + w + 0.5f) {
				cx = x;
				cy += h + 4;
			}
			boolean over = hover(cx, cy, cw, h);
			float on = motion.to(f.id + p.id + i, p.get() == i), hv = motion.to(f.id + p.id + i + "/hover", over);
			c.rect(cx, cy, cw, h, 6, Theme.white(0.06f + 0.05f * hv));
			if (on > 0.01f) {
				c.glow(cx, cy, cw, h, 6, 9, Theme.glow(Theme.accent, 0.32f * on));
				c.gradient(cx, cy, cw, h, 6, Col.fade(Theme.accent, on), Col.fade(Theme.second, on));
			}
			int ink = open ? Col.mix(0xFFBAC7DE, 0xFF0B1424, on) : 0xFF67758F;
			if (!open) c.icon("lock", cx + 11, cy + h / 2, 9, ink);
			c.text(on > 0.5f ? Face.BOLD : Face.BODY, name, cx + (open ? 8 : 19), cy + h / 2, 8.6f, ink);
			if (over && !open) tip = "Waits behind door " + p.doors[i] + " of the advent calendar";
			if (clicked(cx, cy, cw, h)) {
				if (open) {
					p.set(i);
					changed = true;
				}
				tick(open ? 1.15f : 0.7f);
			}
			cx += cw + 4;
		}
		return cy + h - y + 9;
	}

	private float tintRow(Feature f, Tint t, float x, float y, float w) {
		label(t, x, y + 11, w - 40);
		boolean open = picker == t;
		float hv = motion.to(f.id + t.id, open || hover(x, y, w, 22));
		c.glow(x + w - 26, y + 4, 26, 14, 7, 9, Theme.glow(t.argb | 0xFF000000, 0.25f + 0.35f * hv));
		c.rect(x + w - 26, y + 4, 26, 14, 7, t.argb | 0xFF000000);
		c.outline(x + w - 26, y + 4, 26, 14, 7, 1, Theme.white(0.35f + 0.4f * hv));
		c.right(Face.BODY, String.format("#%06X", t.argb & 0xFFFFFF), x + w - 32, y + 11, 8, Theme.MUTED);
		if (clicked(x, y, w, 22)) {
			picker = open ? null : t;
			hsv = Col.toHsv(t.argb);
			tick(1.1f);
		}
		float grow = motion.to(f.id + t.id + "/open", open), full = t.alpha ? 112 : 98;
		if (grow > 0.01f) {
			c.clip(x - 6, y + 22, w + 12, full * grow);
			c.pushAlpha(grow);
			picker(t, x, y + 26, w);
			c.popAlpha();
			c.unclip();
		}
		return 24 + full * grow;
	}

	private void picker(Tint t, float x, float y, float w) {
		if (picker == t && Col.hsv(hsv[0], hsv[1], hsv[2]) != (t.argb | 0xFF000000) && dragging == null) hsv = Col.toHsv(t.argb);
		float h = 46;
		int hue = Col.hsv(hsv[0], 1, 1);
		c.gradient(x, y, w, h, 6, 0xFFFFFFFF, hue);
		c.gradientV(x, y, w, h, 6, 0, 0xFF000000);
		boolean edit = false;
		if (drag(t.id + "/sv", x, y, w, h)) {
			hsv[1] = Math.clamp((localX() - x) / w, 0, 1);
			hsv[2] = 1 - Math.clamp((localY() - y) / h, 0, 1);
			edit = true;
		}
		knob(x + w * hsv[1], y + h * (1 - hsv[2]), Col.hsv(hsv[0], hsv[1], hsv[2]));
		y += h + 6;
		c.hueStrip(x, y, w, 7, 3.5f);
		if (drag(t.id + "/hue", x, y - 2, w, 11)) {
			hsv[0] = Math.clamp((localX() - x) / w, 0, 0.9999f);
			edit = true;
		}
		knob(x + w * hsv[0], y + 3.5f, hue);
		y += 14;
		int a = t.argb >>> 24;
		if (t.alpha) {
			c.rect(x, y, w, 7, 3.5f, Theme.white(0.12f));
			c.gradient(x, y, w, 7, 3.5f, Col.fade(t.argb | 0xFF000000, 0), t.argb | 0xFF000000);
			if (drag(t.id + "/alpha", x, y - 2, w, 11)) {
				a = Math.round(255 * Math.clamp((localX() - x) / w, 0, 1));
				t.argb = a << 24 | t.argb & 0xFFFFFF;
				changed = true;
			}
			knob(x + w * a / 255f, y + 3.5f, t.argb | 0xFF000000);
			y += 14;
		}
		if (edit) {
			t.argb = a << 24 | Col.hsv(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
			changed = true;
		}
		float gap = (w - 12) / (SWATCHES.length - 1);
		for (int i = 0; i < SWATCHES.length; i++) {
			float sx = x + 6 + gap * i;
			float hv = motion.to("swatch" + i, hover(sx - 7, y - 1, 14, 14));
			c.circle(sx, y + 6, 5 + hv, 0xFF000000 | SWATCHES[i]);
			c.outline(sx - 5 - hv, y + 1 - hv, 10 + 2 * hv, 10 + 2 * hv, 5 + hv, 0.7f, Theme.white(0.3f));
			if (clicked(sx - 7, y - 1, 14, 14)) {
				t.argb = a << 24 | SWATCHES[i];
				hsv = Col.toHsv(t.argb);
				changed = true;
				tick(1.2f);
			}
		}
	}

	private void knob(float x, float y, int color) {
		c.circle(x, y, 5.4f, 0xFFFFFFFF);
		c.circle(x, y, 4, color);
	}

	/** Smooth scrolling area. Returns the offset to draw with. */
	protected float scroller(String key, float x, float y, float w, float h, float content, float wheel) {
		float max = Math.max(0, content - h), target = motion.to(key + "/target", 0, 0, 0);
		if (hover(x, y, w, h) && wheel != 0) target -= wheel * 34;
		target = Math.clamp(target, 0, max);
		motion.set(key + "/target", target);
		float at = motion.to(key + "/at", target, 18, 0);
		if (max > 1) {
			float len = Math.max(18, h * h / content);
			c.rect(x + w + 3, y + (h - len) * at / max, 2, len, 1, Theme.white(0.18f));
		}
		return at;
	}

	static String fit(String s, float size, float max) {
		return Canvas.fit(Face.BODY, s, size, max);
	}
}
