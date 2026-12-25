package dev.neko.frostfall.gfx;

import dev.neko.frostfall.gfx.Glyphs.Face;
import dev.neko.frostfall.gfx.Quads.Layer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** Everything Frostfall draws in 2D goes through here; quads are batched and handed to {@code sink}. */
public final class Canvas {
	private static final int FILL = 0, LINE = 1, GLOW = 2, FLAKE = 3, TEXT = 4, SNOW = 5, DISC = 6, BULB = 7, HUE = 8, RING = 9;

	/** Size in GUI pixels. */
	public final int width, height;
	private final Consumer<Quads> sink;
	private final Deque<Matrix3x2f> saved = new ArrayDeque<>();
	private final Deque<int[]> clips = new ArrayDeque<>();
	private final Deque<Float> alphas = new ArrayDeque<>();
	private Matrix3x2f m = new Matrix3x2f();
	private float alpha = 1;
	private Quads quads;

	public Canvas(int width, int height, Consumer<Quads> sink) {
		this.width = width;
		this.height = height;
		this.sink = sink;
	}

	// ------------------------------------------------------------------ state

	public void push() {
		saved.push(new Matrix3x2f(m));
	}

	public void pop() {
		m = saved.pop();
	}

	public void translate(float x, float y) {
		m.translate(x, y);
	}

	public void scale(float s) {
		m.scale(s, s);
	}

	public void scale(float x, float y) {
		m.scale(x, y);
	}

	public void rotate(float radians) {
		m.rotate(radians);
	}

	/** Transforms a local point to GUI pixels. */
	public Vector2f toScreen(float x, float y) {
		return m.transformPosition(x, y, new Vector2f());
	}

	public void pushAlpha(float a) {
		alphas.push(alpha);
		alpha *= a;
	}

	public void popAlpha() {
		alpha = alphas.pop();
	}

	public void clip(float x, float y, float w, float h) {
		flush();
		Vector2f a = toScreen(x, y), b = toScreen(x + w, y + h);
		int[] r = {(int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y)};
		int[] p = clips.peek();
		if (p != null) r = new int[] {Math.max(r[0], p[0]), Math.max(r[1], p[1]), Math.min(r[2], p[2]), Math.min(r[3], p[3])};
		clips.push(new int[] {r[0], r[1], Math.max(r[2], r[0]), Math.max(r[3], r[1])});
	}

	public void unclip() {
		flush();
		clips.pop();
	}

	/** True when a GUI pixel position lies inside the current clip. */
	public boolean inClip(double x, double y) {
		int[] c = clips.peek();
		return c == null || x >= c[0] && y >= c[1] && x < c[2] && y < c[3];
	}

	/** Must be called after drawing, and before anything that is not drawn through this canvas. */
	public void flush() {
		if (quads != null && !quads.isEmpty()) sink.accept(quads);
		quads = null;
	}

	private Quads layer(Layer layer) {
		if (quads == null || quads.layer != layer) {
			flush();
			quads = new Quads();
			quads.layer = layer;
			quads.clip = clips.peek();
		}
		return quads;
	}

	// ------------------------------------------------------------------ shapes

	private void quad(Layer layer, int kind, float x, float y, float w, float h, float pad, float radius, float param, int c0, int c1, int c2, int c3, float nx, float ny, float nz) {
		if (alpha <= 0.003f || ((c0 | c1 | c2 | c3) >>> 24) == 0) return;
		Quads q = layer(layer);
		float hw = w / 2, hh = h / 2, cx = x + hw, cy = y + hh, ex = hw + pad, ey = hh + pad;
		float r = Math.min(radius, Math.min(hw, hh));
		q.vertex(m, cx - ex, cy - ey, param, -ex, -ey, Col.fade(c0, alpha), hw, hh, r, kind, nx, ny, nz);
		q.vertex(m, cx - ex, cy + ey, param, -ex, ey, Col.fade(c3, alpha), hw, hh, r, kind, nx, ny, nz);
		q.vertex(m, cx + ex, cy + ey, param, ex, ey, Col.fade(c2, alpha), hw, hh, r, kind, nx, ny, nz);
		q.vertex(m, cx + ex, cy - ey, param, ex, -ey, Col.fade(c1, alpha), hw, hh, r, kind, nx, ny, nz);
	}

	public void rect(float x, float y, float w, float h, float r, int c) {
		quad(Layer.UI, FILL, x, y, w, h, 1, r, 0, c, c, c, c, 0, 0, 0);
	}

	/** Left to right gradient. */
	public void gradient(float x, float y, float w, float h, float r, int left, int right) {
		quad(Layer.UI, FILL, x, y, w, h, 1, r, 0, left, right, right, left, 0, 0, 0);
	}

	/** Top to bottom gradient. */
	public void gradientV(float x, float y, float w, float h, float r, int top, int bottom) {
		quad(Layer.UI, FILL, x, y, w, h, 1, r, 0, top, top, bottom, bottom, 0, 0, 0);
	}

	public void outline(float x, float y, float w, float h, float r, float thickness, int c) {
		quad(Layer.UI, LINE, x, y, w, h, 1, r, thickness, c, c, c, c, 0, 0, 0);
	}

	public void outlineV(float x, float y, float w, float h, float r, float thickness, int top, int bottom) {
		quad(Layer.UI, LINE, x, y, w, h, 1, r, thickness, top, top, bottom, bottom, 0, 0, 0);
	}

	/** Soft light (or shadow) around a rounded rectangle. */
	public void glow(float x, float y, float w, float h, float r, float spread, int c) {
		quad(Layer.UI, GLOW, x, y, w, h, spread, r, spread, c, c, c, c, 1, 0, 0);
	}

	public void glow(float x, float y, float w, float h, float r, float spread, int left, int right) {
		quad(Layer.UI, GLOW, x, y, w, h, spread, r, spread, left, right, right, left, 1, 0, 0);
	}

	public void disc(float cx, float cy, float r, float falloff, int c) {
		quad(Layer.UI, DISC, cx - r, cy - r, r * 2, r * 2, 0, 0, falloff, c, c, c, c, 0, 0, 0);
	}

	public void circle(float cx, float cy, float r, int c) {
		rect(cx - r, cy - r, r * 2, r * 2, r, c);
	}

	public void ring(float cx, float cy, float r, float thickness, float part, int c) {
		quad(Layer.UI, RING, cx - r, cy - r, r * 2, r * 2, thickness, r, thickness, c, c, c, c, part, 0, 0);
	}

	public void hueStrip(float x, float y, float w, float h, float r) {
		quad(Layer.UI, HUE, x, y, w, h, 1, r, 0, -1, -1, -1, -1, 0, 0, 0);
	}

	/** style 0..1 picks the crystal shape, soft 0..1 blurs it into a dot. */
	public void flake(float cx, float cy, float r, float angle, float style, float soft, int c) {
		push();
		translate(cx, cy);
		if (angle != 0) rotate(angle);
		quad(Layer.UI, FLAKE, -r, -r, r * 2, r * 2, 0, 0, 0, c, c, c, c, style, soft, 0);
		pop();
	}

	/** A hanging light; brightness 0..1 also drives the halo. */
	public void bulb(float cx, float cy, float r, float angle, float brightness, int c) {
		push();
		translate(cx, cy);
		rotate(angle);
		float e = r * 5;
		quad(Layer.UI, BULB, -e, -e, e * 2, e * 2, 0, r, brightness, c, c, c, c, 0, 0, 0);
		pop();
	}

	public void line(float x0, float y0, float x1, float y1, float w, int c) {
		float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
		push();
		translate(x0, y0);
		rotate((float) Math.atan2(dy, dx));
		rect(-w / 2, -w / 2, len + w, w, w / 2, c);
		pop();
	}

	/** One slice of a snow cap between two surface points. */
	public void snow(float x0, float top0, float x1, float top1, float bottom0, float bottom1, float depth, int c) {
		Quads q = layer(Layer.UI);
		c = Col.fade(c, alpha);
		q.vertex(m, x0, top0 - 1, depth, x0, -1, c, 0, 0, 0, SNOW, 0, 0, 0);
		q.vertex(m, x0, bottom0, depth, x0, bottom0 - top0, c, 0, 0, 0, SNOW, 0, 0, 0);
		q.vertex(m, x1, bottom1, depth, x1, bottom1 - top1, c, 0, 0, 0, SNOW, 0, 0, 0);
		q.vertex(m, x1, top1 - 1, depth, x1, -1, c, 0, 0, 0, SNOW, 0, 0, 0);
	}

	// ------------------------------------------------------------------ shader layers

	/** Blurs whatever the world drew behind the interface. Tint alpha is the strength of the tint. */
	public void glass(float x, float y, float w, float h, float r, float blurPixels, int tint, float opacity) {
		pushAlpha(1);
		alpha = 1; // the tint alpha is a mix factor here, fading goes through the normal instead
		float o = opacity * (alphas.peek());
		if (o > 0.003f) quad(Layer.GLASS, 0, x, y, w, h, 1, r, blurPixels, tint, tint, tint, tint, o * 2 - 1, 0, 0);
		popAlpha();
	}

	/** parallax -1..1, light = aurora strength 0..1 */
	public void sky(float x, float y, float w, float h, float r, int scene, boolean rich, float seconds, float px, float py, float light, float opacity) {
		int c = Col.argb(opacity * alpha, 0xFFFFFF);
		full(Layer.SKY, x, y, w, h, seconds, c, r + (rich ? 0.5f : 0), scene, px, py, light * 2 - 1);
	}

	public void frost(float amount, int color) {
		full(Layer.FROST, 0, 0, width, height, amount, Col.fade(color, alpha), 0, 0, 0, 0, 0);
	}

	private void full(Layer layer, float x, float y, float w, float h, float param, int c, float radius, int kind, float nx, float ny, float nz) {
		Quads q = layer(layer);
		q.vertex(m, x, y, param, 0, 0, c, w, h, radius, kind, nx, ny, nz);
		q.vertex(m, x, y + h, param, 0, 1, c, w, h, radius, kind, nx, ny, nz);
		q.vertex(m, x + w, y + h, param, 1, 1, c, w, h, radius, kind, nx, ny, nz);
		q.vertex(m, x + w, y, param, 1, 0, c, w, h, radius, kind, nx, ny, nz);
	}

	// ------------------------------------------------------------------ text and icons

	private void cell(float[] g, float x, float y, float k, float glow, float weight, int left, int right) {
		Quads q = layer(Layer.UI);
		float w = g[2] * k, h = g[3] * k;
		left = Col.fade(left, alpha);
		right = Col.fade(right, alpha);
		q.vertex(m, x, y, glow, g[0], g[1], left, 0, 0, 0, TEXT, weight, 0, 0);
		q.vertex(m, x, y + h, glow, g[0], g[1] + g[3], left, 0, 0, 0, TEXT, weight, 0, 0);
		q.vertex(m, x + w, y + h, glow, g[0] + g[2], g[1] + g[3], right, 0, 0, 0, TEXT, weight, 0, 0);
		q.vertex(m, x + w, y, glow, g[0] + g[2], g[1], right, 0, 0, 0, TEXT, weight, 0, 0);
	}

	private float run(Face face, String s, float x, float cy, float size, float glow, int left, int right) {
		if (alpha <= 0.003f) return 0;
		Glyphs.Font font = Glyphs.FONTS.get(face);
		float k = size / Glyphs.EM, base = cy + font.cap() * k / 2, total = left == right ? 1 : Glyphs.width(face, s, size), pen = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == ' ') {
				pen += font.space() * k;
				continue;
			}
			float[] g = Glyphs.glyph(font, c);
			float adv = g[6] * k;
			cell(g, x + pen + g[4] * k, base + g[5] * k, k, glow, 0, left == right ? left : Col.mix(left, right, pen / total), left == right ? right : Col.mix(left, right, (pen + adv) / total));
			pen += adv;
		}
		return pen;
	}

	/** Draws text vertically centered on {@code cy} and returns its width. */
	public float text(Face face, String s, float x, float cy, float size, int c) {
		return run(face, s, x, cy, size, 0, c, c);
	}

	public float text(Face face, String s, float x, float cy, float size, int left, int right) {
		return run(face, s, x, cy, size, 0, left, right);
	}

	public void centered(Face face, String s, float cx, float cy, float size, int c) {
		run(face, s, cx - Glyphs.width(face, s, size) / 2, cy, size, 0, c, c);
	}

	public void right(Face face, String s, float x, float cy, float size, int c) {
		run(face, s, x - Glyphs.width(face, s, size), cy, size, 0, c, c);
	}

	/** The halo of a text, to be drawn before the text itself. */
	public void textGlow(Face face, String s, float x, float cy, float size, float strength, int left, int right) {
		run(face, s, x, cy, size, strength, left, right);
	}

	/** Shortens a text with an ellipsis until it fits. */
	public static String fit(Face face, String s, float size, float max) {
		if (Glyphs.width(face, s, size) <= max) return s;
		int n = s.length();
		while (n > 0 && Glyphs.width(face, s.substring(0, n) + "…", size) > max) n--;
		return s.substring(0, n).stripTrailing() + "…";
	}

	public void icon(String name, float cx, float cy, float size, int c) {
		float[] g = Glyphs.icon(name);
		float k = size / Glyphs.EM;
		cell(g, cx - g[2] * k / 2, cy - g[3] * k / 2, k, 0, 0, c, c);
	}

	public void iconGlow(String name, float cx, float cy, float size, float strength, int c) {
		float[] g = Glyphs.icon(name);
		float k = size / Glyphs.EM;
		cell(g, cx - g[2] * k / 2, cy - g[3] * k / 2, k, strength, 0, c, c);
	}
}
