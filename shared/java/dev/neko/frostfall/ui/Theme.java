package dev.neko.frostfall.ui;

import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Col;

/** Interface colors. Switching themes blends from one to the next. */
public enum Theme {
	GLACIER(0x6FD3FF, 0xA99BFF, 0x7FF5D6, 0x0A1020),
	BOREALIS(0x4DF0B0, 0x6C7BFF, 0xB6FF8F, 0x071318),
	CANDY(0xFF6B7D, 0xFFD0D6, 0xFF9E6B, 0x180B14),
	ROYAL(0xB28CFF, 0xFF8FD8, 0x7FB4FF, 0x100B20),
	EVERGREEN(0x6BE08A, 0xE8C46A, 0xFF7A6B, 0x08140F),
	GINGERBREAD(0xFFB061, 0xFF7E67, 0xFFE3A8, 0x170E0A);

	public static final int TEXT = 0xFFF1F6FF, MUTED = 0xFF93A3BF, FAINT = 0xFF5E6D89;

	/** Current accent, second accent and highlight (opaque) and the window color. */
	public static int accent, second, third, base;

	private final int[] colors;

	Theme(int... rgb) {
		colors = rgb;
	}

	public int color(int i) {
		return 0xFF000000 | colors[i];
	}

	public static void update(float dt) {
		int[] target = values()[Features.INTERFACE.theme.get()].colors;
		float k = accent == 0 ? 1 : Motion.step(5, dt);
		accent = blend(accent, target[0], k);
		second = blend(second, target[1], k);
		third = blend(third, target[2], k);
		base = blend(base, target[3], k);
	}

	private static int blend(int from, int to, float k) {
		int next = Col.mix(from, 0xFF000000 | to, k);
		// rounding would otherwise stop a few steps before the target
		return next == from ? 0xFF000000 | to : next;
	}

	public static int white(float a) {
		return Col.argb(a, 0xFFFFFF);
	}

	public static int glow(int color, float a) {
		return Col.fade(color, a * Features.INTERFACE.glow.get());
	}
}
