package dev.neko.frostfall.cosmetic;

import dev.neko.frostfall.config.Features;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Physics of the cosmetics. Everything is simulated in model space (pixels, x = left, y = down, z = back),
 * where the player's own movement shows up as wind.
 */
public final class Rig {
	static final int LINKS = 8;
	private static final float SUB = 1 / 3f;

	/** Bend of the hat towards x (left) and z (back). */
	static final float[] hat = new float[2], hatOld = new float[2];
	private static final float[] hatSpeed = new float[2];
	/** 0 = folded, 1 = wide open. */
	static float spread, spreadOld, flap, flapOld;
	private static float spreadSpeed;
	/** Two scarf tails. */
	static final Vector3f[][] tail = new Vector3f[2][LINKS], tailOld = new Vector3f[2][LINKS];
	private static final Vector3f[][] tailBefore = new Vector3f[2][LINKS];
	private static float yaw, headYaw;
	private static int time;

	static {
		for (int t = 0; t < 2; t++) for (int i = 0; i < LINKS; i++) {
			tail[t][i] = new Vector3f(anchor(t)).add(0, i * 1.6f, 0.2f * i);
			tailOld[t][i] = new Vector3f(tail[t][i]);
			tailBefore[t][i] = new Vector3f(tail[t][i]);
		}
	}

	private Rig() {
	}

	static Vector3f anchor(int t) {
		return new Vector3f(t == 0 ? 1.9f : 3.3f, 1.2f, 2.7f);
	}

	public static void tick(LocalPlayer p) {
		time++;
		double vx = p.getX() - p.xo, vy = p.getY() - p.yo, vz = p.getZ() - p.zo;
		if (vx * vx + vy * vy + vz * vz > 16) vx = vy = vz = 0; // teleported
		double b = Math.toRadians(p.yBodyRot);
		double forward = -vx * Math.sin(b) + vz * Math.cos(b), right = -vx * Math.cos(b) - vz * Math.sin(b);
		// the air that streams past the player, in pixels per tick
		Vector3f air = new Vector3f((float) right, (float) vy, (float) forward).mul(16);
		float turn = Mth.wrapDegrees(p.yBodyRot - yaw), headTurn = Mth.wrapDegrees(p.getYHeadRot() - headYaw);
		yaw = p.yBodyRot;
		headYaw = p.getYHeadRot();
		hat(air, headTurn);
		scarf(air, turn);
		wings(p, (float) vy);
	}

	private static void hat(Vector3f air, float turn) {
		float bounce = Features.HAT.bounce.get();
		float[] push = {0.42f + turn * 0.02f * bounce + air.x * 0.05f, 0.50f + Math.clamp(air.z * 0.11f - air.y * 0.03f, -0.7f, 0.9f) * bounce};
		for (int i = 0; i < 2; i++) {
			hatOld[i] = hat[i];
			hatSpeed[i] += (push[i] - hat[i]) * 0.17f;
			hatSpeed[i] *= 0.62f + 0.16f * bounce;
			hat[i] = Math.clamp(hat[i] + hatSpeed[i], -1.5f, 1.5f);
		}
	}

	private static void scarf(Vector3f air, float turn) {
		float flutter = Features.SCARF.wind.get(), link = 1.75f * Features.SCARF.length.get();
		for (int t = 0; t < 2; t++) {
			for (int i = 0; i < LINKS; i++) tailOld[t][i].set(tail[t][i]);
			for (int step = 0; step < 3; step++) {
				float now = time + step * SUB;
				for (int i = 1; i < LINKS; i++) {
					Vector3f p = tail[t][i], before = tailBefore[t][i];
					Vector3f speed = new Vector3f(p).sub(before).mul(0.90f);
					before.set(p);
					float loose = i / (float) LINKS, wave = (float) Math.sin(now * 0.55f - i * 0.9f + t * 1.7f);
					float gale = Math.min(air.length(), 12);
					p.add(speed);
					p.x += (air.x * 0.045f - turn * 0.010f * loose + wave * 0.022f * gale * loose) * flutter;
					p.y += 0.085f + (air.y * 0.030f + wave * 0.012f * gale * loose) * flutter;
					p.z += (air.z * 0.050f + 0.012f + 0.010f * (float) Math.sin(now * 0.11f + i * 0.5f)) * flutter;
				}
				for (int pass = 0; pass < 5; pass++) {
					tail[t][0].set(anchor(t));
					for (int i = 1; i < LINKS; i++) {
						Vector3f a = tail[t][i - 1], p = tail[t][i], d = new Vector3f(p).sub(a);
						float len = Math.max(d.length(), 0.001f), k = (len - link) / len * (i == 1 ? 1 : 0.5f);
						p.sub(d.x * k, d.y * k, d.z * k);
						if (i > 1) a.add(d.x * k, d.y * k, d.z * k);
						// stay outside of the back
						p.z = Math.max(p.z, 2.45f + t * 0.2f);
					}
				}
			}
		}
	}

	private static void wings(LocalPlayer p, float vy) {
		boolean air = !p.onGround() && !p.isInWater();
		float target = air ? vy < 0 ? 1 : 0.85f : p.isSprinting() ? 0.42f : 0.20f + 0.05f * (float) Math.sin(time * 0.05f);
		spreadOld = spread;
		spreadSpeed = (spreadSpeed + (target - spread) * 0.14f) * 0.70f;
		spread += spreadSpeed;
		flapOld = flap;
		flap += (air ? vy > 0 ? 0.75f : 0.30f : 0.07f) * Features.WINGS.flap.get();
	}

	static float mix(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
