package dev.neko.frostfall.gfx;

/** ARGB helpers. */
public final class Col {
	private Col() {
	}

	public static int argb(float a, int rgb) {
		return clamp(a * 255) << 24 | rgb & 0xFFFFFF;
	}

	/** Multiplies the alpha of a color. */
	public static int fade(int argb, float a) {
		return clamp((argb >>> 24) * a) << 24 | argb & 0xFFFFFF;
	}

	public static int mix(int a, int b, float t) {
		t = Math.clamp(t, 0, 1);
		int out = 0;
		for (int s = 0; s < 32; s += 8) out |= clamp((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t) << s;
		return out;
	}

	public static int hsv(float h, float s, float v) {
		h = (h % 1 + 1) % 1 * 6;
		float c = v * s, x = c * (1 - Math.abs(h % 2 - 1)), m = v - c;
		float r = h < 1 || h >= 5 ? c : h < 2 || h >= 4 ? x : 0;
		float g = h >= 1 && h < 3 ? c : h < 4 ? x : 0;
		float b = h >= 3 && h < 5 ? c : h >= 2 ? x : 0;
		return 0xFF000000 | clamp((r + m) * 255) << 16 | clamp((g + m) * 255) << 8 | clamp((b + m) * 255);
	}

	public static float[] toHsv(int rgb) {
		float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
		float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
		float h = d == 0 ? 0 : max == r ? ((g - b) / d % 6 + 6) % 6 : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
		return new float[] {h / 6, max == 0 ? 0 : d / max, max};
	}

	public static float r(int c) {
		return (c >> 16 & 255) / 255f;
	}

	public static float g(int c) {
		return (c >> 8 & 255) / 255f;
	}

	public static float b(int c) {
		return (c & 255) / 255f;
	}

	private static int clamp(float v) {
		return Math.clamp(Math.round(v), 0, 255);
	}
}
