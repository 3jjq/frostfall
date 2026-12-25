package dev.neko.frostfall;

import dev.neko.frostfall.audio.Ambience;
import dev.neko.frostfall.config.Config;
import dev.neko.frostfall.cosmetic.Rig;
import dev.neko.frostfall.world.Effects;
import dev.neko.frostfall.world.Festive;
import net.minecraft.client.Minecraft;

/** Everything that runs outside of rendering. The entry point of each game version calls into this. */
public final class Frostfall {
	private Frostfall() {
	}

	public static void init() {
		Config.load();
	}

	public static void tick(Minecraft mc) {
		Ambience.tick();
		if (mc.player == null || mc.level == null) {
			Festive.reset();
			return;
		}
		if (mc.isPaused()) return;
		Rig.tick(mc.player);
		Effects.tick(mc.player, mc.level);
		Festive.tick(mc.level);
	}
}
