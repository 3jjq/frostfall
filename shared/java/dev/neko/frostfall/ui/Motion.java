package dev.neko.frostfall.ui;

import dev.neko.frostfall.config.Features;
import java.util.HashMap;
import java.util.Map;

/** Frame rate independent easing for values that chase a target. */
public final class Motion {
	private final Map<Object, Float> values = new HashMap<>();
	float dt;

	/** Share of the remaining distance to cover in this frame. */
	public static float step(float speed, float dt) {
		return 1 - (float) Math.exp(-speed * Features.INTERFACE.motion.get() * dt);
	}

	/** Moves the value stored under {@code key} towards the target; new keys start at {@code start}. */
	public float to(Object key, float target, float speed, float start) {
		float v = values.getOrDefault(key, start);
		v += (target - v) * step(speed, dt);
		if (Math.abs(target - v) < 0.0005f) v = target;
		values.put(key, v);
		return v;
	}

	public float to(Object key, boolean on) {
		return to(key, on ? 1 : 0, 14, on ? 1 : 0);
	}

	public void set(Object key, float value) {
		values.put(key, value);
	}

	public static float outCubic(float t) {
		float u = 1 - Math.clamp(t, 0, 1);
		return 1 - u * u * u;
	}

	/** Overshoots a little before it settles. */
	public static float outBack(float t) {
		float u = Math.clamp(t, 0, 1) - 1;
		return 1 + 2.4f * u * u * u + 1.4f * u * u;
	}
}
