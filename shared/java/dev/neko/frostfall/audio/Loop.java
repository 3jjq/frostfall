package dev.neko.frostfall.audio;

import java.util.function.DoubleSupplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** A looping sound that fades towards the wanted volume and ends once it has faded out. */
final class Loop extends AbstractTickableSoundInstance {
	private final DoubleSupplier wanted;

	Loop(String name, SoundSource source, DoubleSupplier wanted) {
		super(SoundEvent.createVariableRangeEvent(Sounds.id(name)), source, SoundInstance.createUnseededRandom());
		this.wanted = wanted;
		looping = true;
		relative = true;
		attenuation = Attenuation.NONE;
		volume = 0.001f;
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		float target = (float) wanted.getAsDouble();
		volume += (target - volume) * 0.04f;
		if (target <= 0 && volume < 0.004f) stop();
	}
}
