package dev.neko.frostfall.audio;

import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.menu.WinterMenu;
import dev.neko.frostfall.world.Climate;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** Decides when the wind, the chimes and the menu music play. */
public final class Ambience {
	private static Loop wind, music;
	private static int nextChime = 300;

	private Ambience() {
	}

	private static double wind() {
		var a = Features.AMBIENCE;
		if (Minecraft.getInstance().player == null || !a.on() || a.coldOnly.on && !Climate.cold) return 0;
		return a.wind.get() * (Climate.outdoors ? 0.7 : 0.16);
	}

	private static double music() {
		boolean menu = Minecraft.getInstance().level == null && Game.screen() != null;
		return menu && Features.JINGLES.on() && Features.MAIN_MENU.on() ? Features.JINGLES.menu.get() * (Game.screen() instanceof WinterMenu ? 0.8 : 0.5) : 0;
	}

	public static void tick() {
		var mc = Minecraft.getInstance();
		if (!mc.isGameLoadFinished()) return; // sounds are not there yet
		var sounds = mc.getSoundManager();
		if (wind() > 0 && (wind == null || !sounds.isActive(wind))) sounds.play(wind = new Loop("wind", SoundSource.AMBIENT, Ambience::wind));
		if (music() > 0) {
			// the game's own menu music would play on top
			mc.getMusicManager().stopPlaying();
			if (music == null || !sounds.isActive(music)) sounds.play(music = new Loop("menu", SoundSource.MUSIC, Ambience::music));
		}
		if (wind() > 0 && Climate.outdoors && --nextChime <= 0) {
			nextChime = ThreadLocalRandom.current().nextInt(500, 1500);
			Sounds.play("chimes", SoundSource.AMBIENT, Features.AMBIENCE.chimes.get(), ThreadLocalRandom.current().nextFloat(0.85f, 1.15f));
		}
	}
}
