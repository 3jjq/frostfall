package dev.neko.frostfall.menu;

import dev.neko.frostfall.gfx.Canvas;
import java.util.Arrays;

/** Snow lying on a horizontal edge: a height profile that grows, evens out and can be shaken off. */
public final class Pile {
	private static final float STEP = 3;
	private float[] h = new float[2];
	private float width;
	private final float seed = (float) Math.random() * 100;

	private void resize(float w) {
		int n = Math.max(2, Math.round(w / STEP) + 1);
		if (n != h.length) h = Arrays.copyOf(h, n);
		width = w;
	}

	/** The highest point the snow can reach at 0..1 along the edge: rounded ends and gentle bumps. */
	private float limit(float t, float max) {
		float x = t * width, end = Math.min(x, width - x) / Math.max(max * 1.6f, 1);
		float bumps = 0.74f + 0.16f * (float) Math.sin(x * 0.045f + seed) + 0.10f * (float) Math.sin(x * 0.13f + seed * 2);
		return max * bumps * (float) Math.sqrt(Math.clamp(end, 0, 1));
	}

	/** Adds a slow steady layer. */
	public void grow(float w, float max, float dt) {
		resize(w);
		for (int i = 0; i < h.length; i++) {
			float l = limit(i / (h.length - 1f), max);
			h[i] = h[i] > l ? Math.max(l, h[i] - dt * 8) : Math.min(l, h[i] + dt * max * 0.09f);
		}
		for (int i = 1; i < h.length - 1; i++) h[i] += ((h[i - 1] + h[i + 1]) / 2 - h[i]) * Math.min(dt * 1.5f, 0.5f);
	}

	/** A flake lands at {@code x}. */
	public void land(float x, float amount) {
		int at = Math.round(x / STEP);
		for (int i = -3; i <= 3; i++) if (at + i > 0 && at + i < h.length - 1) h[at + i] += amount * (1 - Math.abs(i) / 4f);
	}

	public float height(float x) {
		return h[Math.clamp(Math.round(x / STEP), 0, h.length - 1)];
	}

	/** Throws the snow off; x and y are the position of the edge. */
	public void shake(SnowField field, float x, float y, float part) {
		for (int i = 0; i < h.length; i++) {
			float lost = h[i] * part;
			if (lost > 0.4f && Math.random() < 0.75) field.powder(x + i * STEP, y - h[i] * (float) Math.random(), Math.min(lost * 0.28f, 2.2f));
			h[i] -= lost;
		}
	}

	public void draw(Canvas c, float x, float y, int color) {
		float dx = width / (h.length - 1);
		float max = 0;
		for (float v : h) max = Math.max(max, v);
		if (max < 0.3f) return;
		for (int i = 0; i < h.length - 1; i++) {
			float a = h[i], b = h[i + 1];
			if (a + b < 0.1f) continue;
			c.snow(x + i * dx, y - a, x + (i + 1) * dx, y - b, y + skirt(i, a, max), y + skirt(i + 1, b, max), max + 2, color);
		}
	}

	/** The snow hangs a little over the edge. */
	private float skirt(int i, float height, float max) {
		return Math.min(height, 0.25f * max) * (0.62f + 0.38f * (float) Math.sin(i * 0.55f + seed)) + 0.7f;
	}
}
