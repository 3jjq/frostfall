package dev.neko.frostfall.world;

import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Col;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Ambient effects around the player. Everything here is only visible to you. */
public final class Effects {
	private static float walked, spare;
	private static boolean leftFoot;

	private Effects() {
	}

	static double rnd(double min, double max) {
		return ThreadLocalRandom.current().nextDouble(min, max);
	}

	private static boolean chance(double p) {
		return ThreadLocalRandom.current().nextDouble() < p;
	}

	/** Turns a fractional amount into a whole number that is right on average. */
	static int count(double n) {
		return (int) n + (chance(n % 1) ? 1 : 0);
	}

	public static void tick(LocalPlayer player, ClientLevel level) {
		Fx.newTick();
		Climate.tick(player, level);
		if (Features.SNOWFALL.on() && (Climate.cold || !Features.SNOWFALL.coldOnly.on)) snowfall(player, level);
		double dx = player.getX() - player.xo, dz = player.getZ() - player.zo, speed = Math.sqrt(dx * dx + dz * dz);
		boolean walking = player.onGround() && speed > 0.02 && speed < 3 && !player.isSpectator() && !player.isInWater() && !player.isInvisible();
		if (walking) {
			if (Features.TRAIL.on() && (player.isSprinting() || !Features.TRAIL.sprintOnly.on)) trail(player, speed);
			walked += (float) speed;
			if (Features.FOOTPRINTS.on() && walked > 0.95f) {
				walked = 0;
				footprint(player, level, dx, dz);
			}
		}
		if (Features.BREATH.on()) {
			breathe(player, level);
			if (Features.BREATH.others.on) for (Player p : level.players()) if (p != player && p.distanceToSqr(player) < 24 * 24) breathe(p, level);
		}
		if (Features.AURA.on() && !player.isSpectator()) aura(player);
	}

	private static void snowfall(LocalPlayer player, ClientLevel level) {
		var s = Features.SNOWFALL;
		double r = s.radius.get();
		float gust = 0.6f + 0.4f * (float) Math.sin(level.getGameTime() * 0.011);
		double wx = s.wind.get() * 0.055 * gust, wz = s.wind.get() * 0.03 * Math.cos(level.getGameTime() * 0.004);
		int style = s.style.get();
		for (int i = count(s.density.get() * Climate.budget); i > 0 && Fx.room(); i--) {
			// the square root spreads the flakes evenly over the circle
			double a = rnd(0, Math.PI * 2), d = Math.sqrt(rnd(0.001, 1)) * r;
			double fall = rnd(0.045, 0.085) * s.speed.get(), y = player.getEyeY() + rnd(1, 11);
			double x = player.getX() + Math.cos(a) * d - wx / fall * 5, z = player.getZ() + Math.sin(a) * d - wz / fall * 5;
			int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
			if (!level.hasChunkAt(new BlockPos(bx, (int) y, bz)) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) > y) continue;
			String sprite = style == 2 ? chance(0.5) ? "sparkle" : "dot" : style == 1 || chance(0.35) ? "soft" : "flake_" + (int) rnd(0, 3);
			float size = (float) rnd(0.035, 0.085) * s.size.get();
			Fx p = Fx.add(sprite, x, y, z, wx, -fall, wz, size, 260, s.color.argb).alpha(0.95f, 0.04f, 0.06f).spin((float) rnd(-0.06, 0.06)).sway(0.0011f).landing();
			if (style == 2) p.glow();
		}
	}

	private static void trail(LocalPlayer player, double speed) {
		var t = Features.TRAIL;
		int style = t.style.get();
		for (int i = count(t.amount.get() * (player.isSprinting() ? 2.6 : 1.3) * Climate.budget); i > 0; i--) {
			double x = player.getX() + rnd(-0.28, 0.28), y = player.getY() + rnd(0.02, 0.12), z = player.getZ() + rnd(-0.28, 0.28);
			double vx = rnd(-0.03, 0.03), vz = rnd(-0.03, 0.03);
			if (style == 0) {
				if (chance(0.4)) Fx.add("puff_" + (int) rnd(0, 3), x, y, z, vx, rnd(0.01, 0.04), vz, 0.1f, (int) rnd(14, 26), t.color.argb).size(0.10f, 0.30f).alpha(0.42f, 0.1f, 0.8f).motion(0, 0.9f).spin(0.02f);
				else Fx.add("soft", x, y, z, vx * 1.6, rnd(0.05, 0.13), vz * 1.6, (float) rnd(0.025, 0.055), (int) rnd(14, 26), t.color.argb).motion(0.4f, 0.96f);
			} else {
				String sprite = style == 1 ? chance(0.5) ? "sparkle" : "flake_" + (int) rnd(0, 3) : "star";
				int color = style == 1 ? t.color.argb : Col.hsv((float) rnd(0.45, 0.85), 0.45f, 1);
				Fx.add(sprite, x, y + rnd(0, 0.5), z, vx, rnd(0.01, 0.05), vz, (float) rnd(0.05, 0.1), (int) rnd(18, 36), color).size(0.09f, 0.01f).motion(0.02f, 0.94f).spin(0.08f).glow();
			}
		}
	}

	private static void footprint(LocalPlayer player, ClientLevel level, double dx, double dz) {
		BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.06, player.getZ());
		if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return;
		var f = Features.FOOTPRINTS;
		leftFoot = !leftFoot;
		double len = Math.sqrt(dx * dx + dz * dz), side = leftFoot ? 0.14 : -0.14;
		// each print lies a hair higher or lower so that overlapping ones do not flicker
		double x = player.getX() + dz / len * side, y = player.getY() + rnd(0.012, 0.022), z = player.getZ() - dx / len * side;
		float yaw = (float) Math.atan2(dx, -dz);
		int life = Math.round(f.lifetime.get() * 20), light = f.color.argb;
		if (f.patches.on) Fx.add("frost", x, y - 0.004, z, 0, 0, 0, 0.42f, life, light).size(0.12f, 0.46f).alpha(0.55f * f.opacity.get(), 0.02f, 0.4f).flat((float) rnd(0, 6.28));
		Fx.add("footprint", x, y, z, 0, 0, 0, 0.19f, life, light).alpha(f.opacity.get(), 0.01f, 0.4f).flat(yaw);
	}

	private static void breathe(Player p, ClientLevel level) {
		var b = Features.BREATH;
		BlockPos head = BlockPos.containing(p.getEyePosition());
		if (p.isSpectator() || p.isInvisible() || p.isUnderWater()) return;
		if (!b.everywhere.on && !level.getBiome(head).value().coldEnoughToSnow(head, level.getSeaLevel())) return;
		int period = Math.max(10, Math.round(b.interval.get() * (p.isSprinting() ? 11 : 20)));
		if ((p.tickCount + p.getId() * 13) % period > 6) return;
		Vec3 look = p.getViewVector(1), at = p.getEyePosition().add(look.scale(0.42)).add(0, -0.16, 0);
		double mx = (p.getX() - p.xo) * 0.8, mz = (p.getZ() - p.zo) * 0.8;
		for (int i = count(b.amount.get() * 0.8); i > 0; i--) {
			Fx.add("puff_" + (int) rnd(0, 3), at.x, at.y, at.z, look.x * 0.045 + mx + rnd(-0.006, 0.006), look.y * 0.045 + rnd(0.002, 0.012), look.z * 0.045 + mz + rnd(-0.006, 0.006), 0.05f, (int) rnd(22, 38), 0xFFFFFF)
				.size(0.045f, 0.27f).alpha(0.30f, 0.12f, 0.8f).motion(-0.01f, 0.92f).spin(0.015f);
		}
	}

	private static void aura(LocalPlayer player) {
		var a = Features.AURA;
		double t = player.tickCount * 0.11 * a.speed.get();
		boolean comet = a.style.get() == 1;
		spare += a.amount.get() * (comet ? 2 : 0.8f) * Climate.budget;
		int arms = comet ? 2 : 5;
		for (int i = 0; spare >= 1; i++, spare--) {
			double angle = comet ? t * 1.9 + i % arms * Math.PI : t + (int) rnd(0, arms) * Math.PI * 2 / arms;
			double y = comet ? 1.1 + Math.sin(t * 0.8 + i % arms * Math.PI) * 0.8 : rnd(0.2, 1.9), r = comet ? 0.95 : rnd(0.75, 1.05);
			double x = player.getX() + Math.cos(angle) * r, z = player.getZ() + Math.sin(angle) * r;
			String sprite = comet ? "glow" : "flake_" + (int) rnd(0, 3);
			Fx.add(sprite, x, player.getY() + y, z, -Math.sin(angle) * 0.03, comet ? 0 : 0.01, Math.cos(angle) * 0.03, 0.08f, comet ? 16 : 26, a.color.argb)
				.size(comet ? 0.13f : 0.07f, 0.01f).alpha(0.9f, 0.1f, 0.6f).motion(0, 0.95f).spin(comet ? 0 : 0.07f).glow();
		}
	}
}
