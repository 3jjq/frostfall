package dev.neko.frostfall.hud;

import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.config.Features.Widget;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Col;
import dev.neko.frostfall.gfx.Glyphs.Face;
import dev.neko.frostfall.menu.Pile;
import dev.neko.frostfall.menu.SnowField;
import dev.neko.frostfall.ui.HudEditor;
import dev.neko.frostfall.ui.Theme;
import dev.neko.frostfall.world.Climate;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Frost overlay, Christmas lights and the movable widgets. */
public final class Hud {
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static final int[][] PALETTES = {
		{0xFF3B47, 0x3DDC5C, 0x4C8DFF, 0xFFC93D, 0xFF5AC8},
		{0xDDF4FF, 0x8FD6FF, 0x5AA9FF, 0xB9E9FF},
		{0xFFD9A0, 0xFFC873, 0xFFE7C2},
		{0xFF3344, 0xFFF3F3},
		{0x3DFFB0, 0x57C8FF, 0x9A6BFF, 0xE56BFF},
	};
	private static final Pile HOTBAR = new Pile();
	private static final SnowField POWDER = new SnowField();
	private static long last;
	private static float time, frost, shownDegrees, yaw, shake;
	private static boolean grounded;

	private Hud() {
	}

	/** Days until Christmas Eve; 0 from the 24th to the 26th. */
	public static int daysLeft(LocalDate today) {
		LocalDate eve = LocalDate.of(today.getYear(), 12, 24);
		if (today.isAfter(eve.plusDays(2))) eve = eve.plusYears(1);
		return (int) Math.max(0, ChronoUnit.DAYS.between(today, eve));
	}

	/** Drawn before the game's own HUD so that the ice never covers hearts or items. */
	public static void drawFrost(Canvas c) {
		if (Minecraft.getInstance().player != null && frost > 0.01f) c.frost(frost, Features.FROST.color.argb);
	}

	public static void draw(Canvas c) {
		var mc = Minecraft.getInstance();
		if (mc.player == null) return;
		long now = System.nanoTime();
		float dt = Math.min((now - last) / 1e9f, 0.1f);
		last = now;
		time += dt;
		Theme.update(dt);
		frost(mc, dt);
		if (Features.LIGHTS.on()) lights(c, mc, dt);
		if (!(Game.screen() instanceof HudEditor)) for (Widget w : Features.WIDGETS) if (w.on()) widget(c, w, dt);
	}

	private static void frost(Minecraft mc, float dt) {
		var f = Features.FROST;
		float want = 0;
		if (f.on() && !mc.player.isSpectator()) {
			if (f.cold.on && Climate.cold) want = f.coldAmount.get() * (Climate.outdoors ? 1 : 0.6f);
			float hearts = mc.player.getHealth() / 2;
			if (f.health.on && !mc.player.isCreative() && hearts < f.hearts.get()) {
				float pulse = 0.92f + 0.08f * (float) Math.sin(time * 5);
				want = Math.max(want, f.healthAmount.get() * (0.55f + 0.45f * (1 - hearts / f.hearts.get())) * pulse);
			}
		}
		frost += (want - frost) * (1 - (float) Math.exp(-1.6f * dt));
	}

	// ------------------------------------------------------------------ lights

	private static void lights(Canvas c, Minecraft mc, float dt) {
		var l = Features.LIGHTS;
		if (l.top.on) {
			int swags = Math.max(2, Math.round(c.width / 96f));
			float w = c.width / (float) swags;
			for (int i = 0; i < swags; i++) {
				float drop = (10 + 3 * (float) Math.sin(i * 2.4f)) * l.sag.get();
				garland(c, i * w, 0.5f, (i + 1) * w, 0.5f, drop, i * 7, 1);
			}
		}
		if (!l.hotbar.on || mc.player.isSpectator()) return;
		float x = c.width / 2f - 91, y = c.height - 22, w = 182;
		if (l.snow.on) {
			HOTBAR.grow(w, 3.2f, dt * 1.6f);
			boolean ground = mc.player.onGround();
			if (ground && !grounded) HOTBAR.shake(POWDER, x, y, 0.45f);
			if (mc.player.hurtTime > 8) HOTBAR.shake(POWDER, x, y, 0.5f);
			grounded = ground;
			POWDER.update(dt, c.width, c.height, 0, 0, List.of());
		}
		// the garland climbs up on both sides and hangs loosely below the bars
		garland(c, x - 7, c.height + 2, x - 3, y - 1, 0, 3, 0.85f);
		garland(c, x + w + 3, y - 1, x + w + 7, c.height + 2, 0, 5, 0.85f);
		for (int i = 0; i < 4; i++) garland(c, x - 3 + i * 47, y - 1, x - 3 + (i + 1) * 47, y - 1, 2.2f * l.sag.get(), i * 5 + 1, 0.85f);
		if (l.snow.on) {
			HOTBAR.draw(c, x, y - 0.5f, 0xF2FFFFFF);
			POWDER.drawPowder(c);
		}
		bow(c, x - 3, y - 1);
		bow(c, x + w + 3, y - 1);
	}

	private static void bow(Canvas c, float x, float y) {
		for (int s = -1; s <= 1; s += 2) {
			c.push();
			c.translate(x, y);
			c.rotate(s * 0.55f);
			c.rect(s < 0 ? -6 : 0.5f, -2, 5.5f, 4, 1.7f, 0xFFC8202F);
			c.rect(s < 0 ? -4.6f : 2, -0.9f, 2.6f, 1.8f, 0.9f, 0xFF7E0F1C);
			c.pop();
			c.line(x, y, x + s * 3, y + 6, 1.5f, 0xFFB01A28);
		}
		c.circle(x, y, 1.7f, 0xFFE8394A);
	}

	/** Rope, needles and bulbs between two points, hanging down by {@code drop}. */
	private static void garland(Canvas c, float x0, float y0, float x1, float y1, float drop, int seed, float scale) {
		var l = Features.LIGHTS;
		float len = (float) Math.hypot(x1 - x0, y1 - y0) + drop * 0.6f, sway = (float) Math.sin(time * 0.7f + seed) * 0.35f;
		int steps = Math.max(4, Math.round(len / 5));
		float px = x0, py = y0;
		for (int i = 1; i <= steps; i++) {
			float t = i / (float) steps, x = x0 + (x1 - x0) * t + sway * (float) Math.sin(t * Math.PI), y = y0 + (y1 - y0) * t + drop * 4 * t * (1 - t);
			c.line(px, py, x, y, l.greenery.on ? 1.5f * scale : 0.7f, l.greenery.on ? 0xFF14381F : 0xFF26312B);
			if (l.greenery.on) {
				float dx = x - px, dy = y - py, n = Math.max((float) Math.hypot(dx, dy), 0.01f);
				dx /= n;
				dy /= n;
				for (int k = 0; k < 7; k++) {
					float r = noise(seed * 31 + i * 7 + k), q = noise(seed * 17 + i * 13 + k * 3), at = (k + r) / 7, side = k % 2 == 0 ? 1 : -1;
					float bx = px + (x - px) * at, by = py + (y - py) * at, reach = (2.2f + 1.5f * q) * scale;
					float ex = bx + (dx * 0.6f - dy * side) * reach, ey = by + (dy * 0.6f + dx * side) * reach;
					c.line(bx, by, ex, ey, 0.75f * scale, Col.mix(0xFF1B5A2E, 0xFF4E9E57, r));
					if (q > 0.86f) c.circle(ex, ey, 0.7f * scale, 0xE6FFFFFF);
				}
			}
			px = x;
			py = y;
		}
		int bulbs = Math.max(1, Math.round(len / (11 * l.size.get())));
		int[] palette = PALETTES[l.palette.get()];
		for (int i = 0; i < bulbs; i++) {
			float t = (i + 0.5f) / bulbs, x = x0 + (x1 - x0) * t + sway * (float) Math.sin(t * Math.PI), y = y0 + (y1 - y0) * t + drop * 4 * t * (1 - t);
			int n = i + seed * 3;
			float r = 1.75f * scale * l.size.get();
			c.bulb(x, y + r + 1, r, 0.25f * (float) Math.sin(time * 1.1f + n * 1.7f), brightness(n) * l.brightness.get(), 0xFF000000 | palette[Math.floorMod(color(n), palette.length)]);
			c.rect(x - 0.8f * scale, y - 0.2f, 1.6f * scale, 1.7f * scale, 0.4f, 0xFF2C3A33);
		}
	}

	private static float noise(int i) {
		double s = Math.sin(i * 127.1) * 43758.5453;
		return (float) (s - Math.floor(s));
	}

	private static int color(int n) {
		return Features.LIGHTS.animation.get() == 4 ? n + (int) (time * 3 * Features.LIGHTS.speed.get()) : n;
	}

	private static float brightness(int n) {
		float t = time * Features.LIGHTS.speed.get();
		return switch (Features.LIGHTS.animation.get()) {
			case 0 -> 0.55f + 0.45f * (float) Math.sin(t * (1.4f + noise(n) * 1.8f) + n * 2.6f);
			case 1 -> 0.5f + 0.5f * (float) Math.sin(t * 2.6f - n * 0.55f);
			case 2 -> Math.floorMod(n - (int) (t * 4), 3) == 0 ? 1 : 0.22f;
			case 4 -> 0.75f + 0.25f * (float) Math.sin(t * 6 + n);
			default -> 1;
		};
	}

	// ------------------------------------------------------------------ widgets

	public static float width(Widget w) {
		return (w == Features.GLOBE ? 52 : w == Features.THERMOMETER ? 104 : w == Features.COUNTDOWN ? 112 : 84) * w.scale.get();
	}

	public static float height(Widget w) {
		return (w == Features.GLOBE ? 58 : 30) * w.scale.get();
	}

	/** Draws a widget at its saved place inside a view of the canvas size. */
	public static void widget(Canvas c, Widget w, float dt) {
		c.push();
		c.translate(w.x.get() * (c.width - width(w)), w.y.get() * (c.height - height(w)));
		c.scale(w.scale.get());
		if (w == Features.GLOBE) globe(c, dt);
		else {
			float wide = width(w) / w.scale.get();
			if (w.background.on) {
				if (Minecraft.getInstance().level != null && Features.INTERFACE.blur.get() > 0) c.glass(0, 0, wide, 30, 9, Features.INTERFACE.blur.get() * 0.6f, Col.fade(Theme.base, 0.55f), 1);
				else c.rect(0, 0, wide, 30, 9, Col.fade(Theme.base, 0.72f));
				c.outlineV(0, 0, wide, 30, 9, 0.7f, Theme.white(0.28f), Theme.white(0.07f));
			}
			if (w == Features.COUNTDOWN) countdown(c);
			else if (w == Features.THERMOMETER) thermometer(c, dt);
			else clock(c);
		}
		c.pop();
	}

	private static void countdown(Canvas c) {
		int days = daysLeft(LocalDate.now());
		c.ring(15, 15, 9, 2, 1, Theme.white(0.12f));
		c.ring(15, 15, 9, 2, Math.max(0.02f, 1 - Math.min(days, 24) / 24f), Theme.accent);
		c.icon("gift", 15, 15, 8.5f, 0xFFFFFFFF);
		c.text(Face.BOLD, days == 0 ? "Merry Christmas" : days == 1 ? "1 day" : days + " days", 30, 11, 9, Theme.TEXT);
		c.text(Face.BODY, days == 0 ? "Enjoy the snow" : "until Christmas Eve", 30, 21, 6.8f, 0xFFB5C3DA);
	}

	private static void thermometer(Canvas c, float dt) {
		shownDegrees += (Climate.degrees - shownDegrees) * (1 - (float) Math.exp(-3 * dt));
		float t = Math.clamp((shownDegrees + 20) / 65, 0.04f, 1);
		int color = shownDegrees < 0 ? Col.mix(0xFF5AA9FF, 0xFFBFE8FF, (shownDegrees + 20) / 20) : Col.mix(0xFF7FF5D6, 0xFFFF6B4D, shownDegrees / 38);
		c.rect(12, 5, 5, 16, 2.5f, Theme.white(0.16f));
		c.rect(13, 20 - 14 * t, 3, 14 * t + 2, 1.5f, color);
		c.disc(14.5f, 22, 9, 1.8f, Theme.glow(color, 0.5f));
		c.circle(14.5f, 22, 3.8f, color);
		c.text(Face.BOLD, Math.round(shownDegrees) + " °C", 27, 11, 9, Theme.TEXT);
		c.text(Face.BODY, Canvas.fit(Face.BODY, Climate.biome, 6.8f, 72), 27, 21, 6.8f, 0xFFB5C3DA);
	}

	private static void clock(Canvas c) {
		c.icon("clock", 15, 15, 13, Theme.accent);
		c.text(Face.BOLD, LocalTime.now().format(CLOCK), 28, 11, 9.5f, Theme.TEXT);
		c.text(Face.BODY, Minecraft.getInstance().getFps() + " FPS", 28, 21, 6.8f, 0xFFB5C3DA);
	}

	private static void globe(Canvas c, float dt) {
		var player = Minecraft.getInstance().player;
		float turned = player == null ? 0 : Math.abs(player.getYRot() - yaw);
		if (player != null) yaw = player.getYRot();
		shake = Math.min(1, shake * (float) Math.exp(-0.9f * dt) + Math.min(turned, 60) * 0.012f);
		c.gradientV(11, 45, 30, 9, 3, 0xFF7A4A33, 0xFF4B2A1E);
		c.rect(8, 51, 36, 5, 2.5f, 0xFF5E3626);
		c.disc(26, 26, 34, 1.6f, Theme.glow(Theme.accent, 0.22f));
		c.gradientV(4, 3, 44, 44, 22, 0xD91B3358, 0xD93E6C9B);
		c.rect(9.5f, 37, 33, 8.5f, 4.2f, 0xFFEDF6FF);
		for (int i = 0; i < 3; i++) {
			float w = 15 - i * 4, y = 34 - i * 6;
			c.push();
			c.translate(26, y);
			c.rotate(0.7854f);
			c.rect(-w / 2.83f, -w / 2.83f, w / 1.415f, w / 1.415f, 1, Col.mix(0xFF23683C, 0xFF3F9958, i / 2f));
			c.pop();
			c.rect(26 - w / 2, y, w, 2.2f, 1.1f, 0xFFEDF6FF);
		}
		c.icon("star", 26, 14, 6, 0xFFFFD86B);
		for (int i = 0; i < 26; i++) {
			float n = noise(i), k = noise(i + 50), speed = 0.05f + 0.10f * n + 0.3f * shake;
			float fall = (k + time * speed) % 1, wild = shake * 8 * (float) Math.sin(time * (3 + n * 5) + i);
			float y = 7 + 35 * fall, half = (float) Math.sqrt(Math.max(0, 20 * 20 - (y - 25) * (y - 25)));
			c.circle(26 + Math.clamp((n * 2 - 1) * 20 + wild, -half, half), y, 0.55f + 0.45f * k, 0xE6FFFFFF);
		}
		c.outlineV(4, 3, 44, 44, 22, 1, 0xCCFFFFFF, 0x4DFFFFFF);
		c.push();
		c.translate(16, 14);
		c.rotate(-0.7f);
		c.rect(-6, -1.4f, 12, 2.8f, 1.4f, 0x73FFFFFF);
		c.pop();
	}

}
