package dev.neko.frostfall.world;

import dev.neko.frostfall.config.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/** What the surroundings feel like and how much the effects may spend, refreshed once per tick. */
public final class Climate {
	public static boolean cold, outdoors;
	/** Degrees Celsius, purely for show. */
	public static float degrees;
	public static String biome = "";
	/** 1 = full effects, lower while the frame rate is below the wanted minimum. */
	public static float budget = 1;

	private Climate() {
	}

	static void tick(LocalPlayer player, ClientLevel level) {
		BlockPos pos = BlockPos.containing(player.getEyePosition());
		var holder = level.getBiome(pos);
		cold = holder.value().coldEnoughToSnow(pos, level.getSeaLevel());
		outdoors = level.canSeeSky(pos);
		// 0.15 is the game's snow line; it drops slowly above y 80 like in the real rule
		float warmth = holder.value().getBaseTemperature() - Math.max(0, pos.getY() - 80) * 0.00125f;
		degrees = (warmth - 0.15f) * 28;
		if (cold && degrees > 0) degrees = -1;
		biome = holder.unwrapKey().map(k -> title(k.identifier().getPath())).orElse("Unknown");
		var p = Features.PERFORMANCE;
		boolean slow = p.adaptive.on && Minecraft.getInstance().getFps() < p.fps.get();
		budget = Math.clamp(budget + (slow ? -0.03f : 0.01f), 0.15f, 1);
	}

	private static String title(String path) {
		StringBuilder out = new StringBuilder();
		for (String word : path.substring(path.lastIndexOf('/') + 1).split("_"))
			if (!word.isEmpty()) out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		return out.toString();
	}
}
