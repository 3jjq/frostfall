package dev.neko.frostfall.ui;

import dev.neko.frostfall.audio.Sounds;
import dev.neko.frostfall.compat.FrostScreen;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs;
import dev.neko.frostfall.gfx.Glyphs.Face;
import org.joml.Vector2f;

/**
 * Immediate mode base: widgets are drawn and asked for clicks in the same call. Clicks are queued and
 * handled in the next frame. All coordinates are logical units, 540 of them fill the screen height.
 */
public abstract class Ui extends FrostScreen {
	protected final Motion motion = new Motion();
	protected Canvas c;
	/** Mouse and view size in logical units. */
	protected float mx, my, vw, vh, dt, time;
	protected boolean down;
	private int pending = -1, button = -1;
	private float scale = 1;
	private float rawX, rawY;
	/** The control that is being dragged. */
	protected Object dragging;

	protected Ui(String title) {
		super(title);
	}

	protected abstract void frame();

	protected float unitScale() {
		return 1;
	}

	@Override
	protected final void draw(Canvas canvas, float x, float y, float delta) {
		c = canvas;
		dt = motion.dt = delta;
		time += delta;
		rawX = x;
		rawY = y;
		scale = Math.min(canvas.height / 540f, canvas.width / 860f) * unitScale();
		vw = canvas.width / scale;
		vh = canvas.height / scale;
		mx = x / scale;
		my = y / scale;
		button = pending;
		pending = -1;
		if (!down) dragging = null;
		Theme.update(delta);
		c.push();
		c.scale(scale);
		frame();
		c.pop();
		button = -1;
	}

	@Override
	protected boolean click(float x, float y, int b) {
		pending = b;
		down = b == 0;
		return true;
	}

	@Override
	protected void release(float x, float y) {
		down = false;
	}

	protected boolean hover(float x, float y, float w, float h) {
		Vector2f a = c.toScreen(x, y), b = c.toScreen(x + w, y + h);
		return dragging == null && rawX >= a.x && rawY >= a.y && rawX < b.x && rawY < b.y && c.inClip(rawX, rawY);
	}

	/** Consumes a click with the given mouse button inside the area. */
	protected boolean clicked(float x, float y, float w, float h, int which) {
		if (button != which || !hover(x, y, w, h)) return false;
		button = -1;
		return true;
	}

	protected boolean clicked(float x, float y, float w, float h) {
		return clicked(x, y, w, h, 0);
	}

	/** Swallows whatever click is left, so that nothing below reacts. */
	protected void swallow() {
		button = -1;
	}

	/** True from the press inside the area until the mouse is released. */
	protected boolean drag(Object key, float x, float y, float w, float h) {
		if (dragging == null && clicked(x, y, w, h)) dragging = key;
		return key.equals(dragging);
	}

	/** Mouse x inside the current transform. */
	protected float localX() {
		Vector2f o = c.toScreen(0, 0), e = c.toScreen(1, 0);
		return (rawX - o.x) / (e.x - o.x);
	}

	protected float localY() {
		Vector2f o = c.toScreen(0, 0), e = c.toScreen(0, 1);
		return (rawY - o.y) / (e.y - o.y);
	}

	protected static void tick(float pitch) {
		Sounds.ui("ui.tick", pitch);
	}

	// ------------------------------------------------------------------ shared pieces

	/** Rounded surface that lights up with t = 0..1. */
	protected void card(float x, float y, float w, float h, float r, float t) {
		if (t > 0) c.glow(x, y, w, h, r, 14, Theme.glow(Theme.accent, 0.16f * t));
		c.rect(x, y, w, h, r, Theme.white(0.045f + 0.035f * t));
		c.outlineV(x, y, w, h, r, 0.8f, Theme.white(0.13f + 0.12f * t), Theme.white(0.04f + 0.05f * t));
	}

	protected void toggle(Object key, float x, float y, float s, boolean on) {
		float t = motion.to(key + "/toggle", on), w = 26 * s, h = 14 * s;
		if (t > 0.01f) c.glow(x, y, w, h, h / 2, 9 * s, Theme.glow(Theme.accent, 0.42f * t));
		c.rect(x, y, w, h, h / 2, Theme.white(0.11f));
		c.gradient(x, y, w, h, h / 2, Col.fade(Theme.accent, t), Col.fade(Theme.second, t));
		float r = 5 * s, cx = x + h / 2 + (w - h) * t;
		// the knob turns into a small snowflake while it is on
		c.circle(cx, y + h / 2, r, 0xFFF7FBFF);
		if (t > 0.05f) c.icon("flake", cx, y + h / 2, 7.4f * s, Col.fade(0xFF2C6FA8, t));
	}

	protected boolean button(String id, String label, String icon, float x, float y, float w, float h, boolean primary) {
		boolean over = hover(x, y, w, h);
		float t = motion.to("button/" + id, over);
		if (primary) {
			c.glow(x, y, w, h, h / 2.6f, 12 + 8 * t, Theme.glow(Theme.accent, 0.30f + 0.3f * t), Theme.glow(Theme.second, 0.30f + 0.3f * t));
			c.gradient(x, y, w, h, h / 2.6f, Theme.accent, Theme.second);
			c.gradientV(x, y, w, h, h / 2.6f, Theme.white(0.22f + 0.12f * t), 0);
		} else card(x, y, w, h, h / 2.6f, t);
		int ink = primary ? 0xFF0B1424 : Col.mix(0xFFC9D5EA, 0xFFFFFFFF, t);
		float tw = Glyphs.width(Face.BOLD, label, 9.5f), iw = icon == null ? 0 : 15, start = x + (w - tw - iw) / 2;
		if (icon != null) c.icon(icon, start + 5, y + h / 2, 10.5f, ink);
		c.text(Face.BOLD, label, start + iw, y + h / 2, 9.5f, ink);
		boolean hit = clicked(x, y, w, h);
		if (hit) tick(1.1f);
		return hit;
	}

	/** Night sky for screens that are opened without a world. */
	protected void backdrop(float dim) {
		var m = Features.MAIN_MENU;
		float p = m.parallax.get();
		c.sky(0, 0, vw, vh, 0, m.scene.get(), m.detail.on, time + 40, Math.clamp((mx / vw * 2 - 1) * p * 0.5f, -1, 1), Math.clamp((my / vh * 2 - 1) * p * 0.5f, -1, 1), m.aurora.get(), 1);
		if (dim > 0) c.rect(-2, -2, vw + 4, vh + 4, 0, Col.argb(dim, 0x050A16));
	}
}
