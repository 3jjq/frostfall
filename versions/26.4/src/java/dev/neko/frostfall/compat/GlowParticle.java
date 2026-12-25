package dev.neko.frostfall.compat;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;

/** Version independent base for translucent particles that can ignore the light level. */
public abstract class GlowParticle extends SingleQuadParticle {
	protected boolean glowing;

	protected GlowParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
		super(level, x, y, z, sprite);
	}

	/** Called for every frame before the particle is drawn; distance is measured to the camera. */
	protected abstract void refresh(float partial, double distance);

	@Override
	public void extract(QuadParticleRenderState state, Camera camera, float partial) {
		refresh(partial, camera.position().distanceTo(new Vec3(x, y, z)));
		super.extract(state, camera, partial);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	protected int getLightCoords(float partial) {
		return glowing ? 0xF000F0 : super.getLightCoords(partial);
	}
}
