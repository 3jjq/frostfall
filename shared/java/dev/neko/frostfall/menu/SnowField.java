package dev.neko.frostfall.menu;

import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Col;
import java.util.ArrayList;
import java.util.List;

/** Layered 2D snow with wind gusts. Depth 0 is far away, 1 is right in front of the camera. */
public final class SnowField {
	/** An edge that catches flakes. */
	public record Edge(float x, float y, float w, Pile pile) {
	}

	private static final class Flake {
		float x, y, z, r, angle, spin, phase, style, vx, vy, life = Float.MAX_VALUE;
	}

	private final List<Flake> flakes = new ArrayList<>();
	private final List<Flake> powder = new ArrayList<>();
	private float width, height, time, mouseX, mouseY, mouseVx, mouseVy;

	private static float rnd(float min, float max) {
		return min + (float) Math.random() * (max - min);
	}

	private Flake spawn(boolean anywhere) {
		Flake f = new Flake();
		f.z = (float) Math.pow(Math.random(), 1.6);
		f.r = 1.1f + f.z * f.z * 5.5f + rnd(0, 0.7f);
		f.x = rnd(-20, width + 20);
		f.y = anywhere ? rnd(0, height) : rnd(-30, -8);
		f.angle = rnd(0, 6.28f);
		f.spin = rnd(-0.9f, 0.9f);
		f.phase = rnd(0, 6.28f);
		f.style = (float) Math.random();
		return f;
	}

	void powder(float x, float y, float r) {
		if (powder.size() > 400) return;
		Flake f = new Flake();
		f.x = x;
		f.y = y;
		f.r = r + 0.5f;
		f.vx = rnd(-26, 26) + mouseVx * 0.05f;
		f.vy = rnd(-34, 6);
		f.life = rnd(0.5f, 1.3f);
		powder.add(f);
	}

	private float wind(float y) {
		float gust = 0.55f + 0.45f * (float) Math.sin(time * 0.37f) * (float) Math.sin(time * 0.13f + 1);
		return Features.MENU_SNOW.wind.get() * 34 * (gust + 0.25f * (float) Math.sin(time * 0.8f + y * 0.012f));
	}

	public void update(float dt, float w, float h, float mx, float my, List<Edge> edges) {
		var s = Features.MENU_SNOW;
		boolean first = width == 0;
		width = w;
		height = h;
		time += dt;
		if (dt > 0) {
			float k = Math.min(dt * 12, 1);
			mouseVx += (Math.clamp((mx - mouseX) / dt, -900, 900) - mouseVx) * k;
			mouseVy += (Math.clamp((my - mouseY) / dt, -900, 900) - mouseVy) * k;
		}
		if (first) mouseVx = mouseVy = 0;
		mouseX = mx;
		mouseY = my;

		// amounts are meant for a 960 x 540 interface, smaller ones get fewer flakes
		int wanted = s.on() ? Math.round(s.amount.get() * Math.clamp(w * h / 518400f, 0.3f, 1.6f)) : 0;
		while (flakes.size() < wanted) flakes.add(spawn(true));
		while (flakes.size() > wanted) flakes.removeLast();

		float push = s.push.get();
		for (int i = 0; i < flakes.size(); i++) {
			Flake f = flakes.get(i);
			float near = 0.3f + 0.7f * f.z;
			float px = f.x + shiftX(f), py = f.y + shiftY(f), dx = px - mx, dy = py - my, d2 = dx * dx + dy * dy, reach = 46 * near;
			if (push > 0 && d2 < reach * reach) {
				float d = (float) Math.sqrt(d2) + 0.01f, k = (1 - d / reach) * push * near;
				float speed = Math.min(Math.abs(mouseVx) + Math.abs(mouseVy), 900);
				f.vx += (dx / d * (30 + speed * 0.5f) + mouseVx * 0.6f) * k * dt * 6;
				f.vy += (dy / d * (30 + speed * 0.5f) + mouseVy * 0.6f) * k * dt * 6;
			}
			float drag = (float) Math.exp(-2.2f * dt);
			f.vx *= drag;
			f.vy *= drag;
			float sway = (float) Math.sin(time * (0.7f + f.style) + f.phase) * 9;
			float before = py;
			f.x += (f.vx + (wind(f.y) + sway) * near) * dt;
			f.y += (f.vy + 38 * near * s.speed.get()) * dt;
			f.angle += (f.spin + f.vx * 0.02f) * dt;
			if (f.z > 0.12f) for (Edge e : edges) {
				float ex = f.x + shiftX(f) - e.x;
				if (ex < 0 || ex > e.w) continue;
				float top = e.y - e.pile.height(ex), now = f.y + shiftY(f);
				if (before <= top + 1 && now >= top - f.r * 0.3f && now < e.y + 6) {
					e.pile.land(ex, 0.35f * f.r * 0.35f);
					flakes.set(i, spawn(false));
					break;
				}
			}
			if (f.y > h + 16 || f.y < -60) flakes.set(i, spawn(false));
			if (f.x < -26) f.x += w + 50;
			if (f.x > w + 26) f.x -= w + 50;
		}
		powder.removeIf(p -> {
			p.life -= dt;
			p.vy += 190 * dt;
			p.vx += wind(p.y) * dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
			return p.life <= 0;
		});
	}

	private float shiftX(Flake f) {
		return (width / 2 - mouseX) * 0.07f * Features.MENU_SNOW.depth.get() * f.z;
	}

	private float shiftY(Flake f) {
		return (height / 2 - mouseY) * 0.05f * Features.MENU_SNOW.depth.get() * f.z;
	}

	/** Draws all flakes between two depths; the closest ones are out of focus. */
	public void draw(Canvas c, float from, float to) {
		var s = Features.MENU_SNOW;
		int style = s.style.get();
		for (Flake f : flakes) {
			if (f.z < from || f.z >= to) continue;
			float blur = Math.max(0, (f.z - 0.72f) / 0.28f), a = (0.32f + 0.68f * f.z) * (1 - 0.55f * blur);
			boolean dot = style == 2 || style == 0 && f.style < 0.45f;
			float soft = dot ? 1 : blur * 0.85f, r = f.r * s.size.get() * (1 + blur * 0.6f) * (dot ? 0.75f : 1);
			c.flake(f.x + shiftX(f), f.y + shiftY(f), r, f.angle, f.style, soft, Col.fade(s.color.argb, a));
		}
	}

	public void drawPowder(Canvas c) {
		for (Flake p : powder) c.flake(p.x, p.y, p.r * 1.5f, 0, 0, 1, Col.fade(Features.MENU_SNOW.color.argb, Math.min(p.life * 2, 1)));
	}
}
