package dev.neko.frostfall.world;

import static dev.neko.frostfall.world.Effects.count;
import static dev.neko.frostfall.world.Effects.rnd;

import dev.neko.frostfall.audio.Sounds;
import dev.neko.frostfall.config.Features;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Hit bursts and kill effects. */
public final class Festive {
	private static final int[] LIGHTS = {0xFF4D5A, 0x4DF07A, 0x5AA8FF, 0xFFD45A, 0xFF7BE0};
	private static final int MEMORY = 100;
	/** Entities hit by the player and the ticks left in which their death counts as a kill. */
	private static final Map<Integer, Integer> TARGETS = new HashMap<>();
	private static double treeX, treeY, treeZ;
	private static int tree;

	private Festive() {
	}

	private static int light() {
		return LIGHTS[(int) rnd(0, LIGHTS.length)];
	}

	public static void hit(Entity target) {
		if (!(target instanceof LivingEntity living) || !living.isAlive()) return;
		TARGETS.put(target.getId(), MEMORY);
		var h = Features.HITS;
		if (!h.on()) return;
		double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.62, z = target.getZ(), w = target.getBbWidth() * 0.45;
		int style = h.style.get();
		for (int i = count(h.amount.get() * 14); i > 0; i--) {
			double a = rnd(0, Math.PI * 2), s = rnd(0.06, 0.2), up = rnd(0.02, 0.24);
			double px = x + Math.cos(a) * w, pz = z + Math.sin(a) * w, vx = Math.cos(a) * s, vz = Math.sin(a) * s;
			boolean special = i % 3 != 0;
			if (style == 0 || !special) {
				Fx.add(i % 2 == 0 ? "soft" : "flake_" + (int) rnd(0, 3), px, y, pz, vx, up, vz, (float) rnd(0.05, 0.11), (int) rnd(14, 30), h.color.argb).motion(0.5f, 0.92f).spin(0.12f).glow();
				continue;
			}
			String sprite = switch (style) {
				case 1 -> "bauble";
				case 2 -> "star";
				case 3 -> "gift";
				default -> "cane";
			};
			int color = style == 4 ? 0xFFFFFF : style == 2 ? 0xFFE28A : light();
			Fx p = Fx.add(sprite, px, y, pz, vx, up, vz, 0.11f, (int) rnd(20, 38), color).size(0.13f, 0.08f).motion(0.8f, 0.95f).spin((float) rnd(-0.25, 0.25));
			if (style == 2) p.glow();
		}
		if (h.ring.on) Fx.add("ring", x, target.getY() + 0.06, z, 0, 0, 0, 0.2f, 12, h.color.argb).size(0.2f, 1.5f).alpha(0.75f, 0.02f, 0.9f).flat(0).glow();
		if (Features.JINGLES.on()) Sounds.play("hit", SoundSource.PLAYERS, Features.JINGLES.hit.get(), (float) rnd(0.92, 1.18));
	}

	public static void tick(ClientLevel level) {
		TARGETS.entrySet().removeIf(e -> {
			Entity target = level.getEntity(e.getKey());
			if (!(target instanceof LivingEntity living)) return true;
			if (living.isDeadOrDying()) {
				kill(living);
				return true;
			}
			e.setValue(e.getValue() - 1);
			return e.getValue() <= 0;
		});
		if (tree > 0) growTree();
	}

	private static void kill(LivingEntity target) {
		var k = Features.KILLS;
		if (!k.on() || k.players.on && !(target instanceof Player)) return;
		double x = target.getX(), y = target.getY(), z = target.getZ();
		switch (k.style.get()) {
			case 0 -> nova(x, y, z, target.getBbHeight());
			case 1 -> {
				treeX = x;
				treeY = y;
				treeZ = z;
				tree = 30;
			}
			default -> gifts(x, y + 0.4, z);
		}
		if (Features.JINGLES.on()) Sounds.play("kill", SoundSource.PLAYERS, Features.JINGLES.kill.get(), 1);
	}

	private static void nova(double x, double y, double z, double height) {
		for (int r = 0; r < 3; r++) Fx.add("ring", x, y + 0.05 + r * 0.02, z, 0, 0, 0, 0.3f, 16 + r * 8, 0xBFE8FF).size(0.3f, 2.2f + r * 1.1f).alpha(0.85f - r * 0.2f, 0.02f, 0.9f).flat(0).glow();
		Fx.add("glow", x, y + height / 2, z, 0, 0, 0, 0.6f, 14, 0xD8F2FF).size(0.8f, 2.6f).alpha(0.7f, 0.05f, 0.9f).glow();
		int n = count(60 * Features.KILLS.amount.get());
		for (int i = 0; i < n; i++) {
			// evenly spread directions on a sphere
			double v = 1 - 2 * (i + 0.5) / n, a = i * 2.39996, r = Math.sqrt(1 - v * v), s = rnd(0.16, 0.34);
			Fx.add(i % 3 == 0 ? "sparkle" : "flake_" + i % 3, x, y + height / 2, z, Math.cos(a) * r * s, v * s + 0.05, Math.sin(a) * r * s, 0.12f, (int) rnd(26, 46), i % 2 == 0 ? 0xFFFFFF : 0x9FDCFF)
				.size(0.14f, 0.04f).motion(0.25f, 0.88f).spin(0.1f).glow();
		}
	}

	/** A tree of lights that is drawn from the ground up. */
	private static void growTree() {
		int step = 30 - tree--;
		if (tree == 0) {
			Fx.add("star", treeX, treeY + 2.75, treeZ, 0, 0, 0, 0.3f, 44, 0xFFE07A).size(0.42f, 0.30f).alpha(1, 0.05f, 0.4f).spin(0.03f).glow();
			Fx.add("glow", treeX, treeY + 2.75, treeZ, 0, 0, 0, 0.5f, 44, 0xFFE9A8).size(0.4f, 1).alpha(0.6f, 0.05f, 0.6f).glow();
			return;
		}
		double h = step / 30.0;
		int n = count(6 * Features.KILLS.amount.get());
		for (int i = 0; i < n; i++) {
			double at = h + i / (30.0 * n), a = at * 26, r = (1 - at) * 1.15;
			double x = treeX + Math.cos(a) * r, y = treeY + 0.15 + at * 2.5, z = treeZ + Math.sin(a) * r;
			Fx.add("soft", x, y, z, 0, 0, 0, 0.09f, 70 - step, 0x57D67C).size(0.10f, 0.05f).alpha(0.95f, 0.05f, 0.3f).glow();
			if (i == 0) Fx.add("glow", x, y, z, 0, 0, 0, 0.16f, 76 - step, light()).alpha(1, 0.05f, 0.3f).glow();
		}
	}

	private static void gifts(double x, double y, double z) {
		for (int i = count(36 * Features.KILLS.amount.get()); i > 0; i--) {
			double a = rnd(0, Math.PI * 2), s = rnd(0.02, 0.16);
			String sprite = i % 4 == 0 ? "cane" : i % 4 == 1 ? "bauble" : i % 4 == 2 ? "star" : "gift";
			Fx.add(sprite, x, y, z, Math.cos(a) * s, rnd(0.22, 0.5), Math.sin(a) * s, 0.15f, (int) rnd(34, 58), i % 4 == 0 ? 0xFFFFFF : light()).size(0.17f, 0.12f).alpha(1, 0.02f, 0.25f).motion(0.9f, 0.97f).spin((float) rnd(-0.2, 0.2));
		}
		Fx.add("glow", x, y + 0.5, z, 0, 0, 0, 1, 16, 0xFFE3B0).size(0.7f, 2.2f).alpha(0.7f, 0.05f, 0.9f).glow();
	}

	public static void reset() {
		TARGETS.clear();
		tree = 0;
	}
}
