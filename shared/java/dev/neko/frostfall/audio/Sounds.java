package dev.neko.frostfall.audio;

import dev.neko.frostfall.config.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/** Plays the mod's own sounds (made by tools/sounds.py) on the client only. */
public final class Sounds {
	private Sounds() {
	}

	static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("frostfall", name);
	}

	public static void play(String name, SoundSource source, float volume, float pitch) {
		if (volume <= 0) return;
		Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id(name), source, volume, pitch,
			SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
	}

	public static void ui(String name, float pitch) {
		if (Features.JINGLES.on()) play(name, SoundSource.UI, Features.JINGLES.ui.get(), pitch);
	}
}
