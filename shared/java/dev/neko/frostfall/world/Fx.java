package dev.neko.frostfall.world;

import dev.neko.frostfall.compat.GlowParticle;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Col;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Quaternionf;

/** The one particle behind all world effects; callers adjust its fields before it is shown. */
public final class Fx extends GlowParticle {
	private static int alive, counting;

	float from, to, peak = 1, in = 0.1f, out = 0.5f, spin, sway;
	/** Height at which the particle settles, or NaN. */
	double floor = Double.NaN;
	private boolean flat, landed;
	private float yaw;
	private final float phase = random.nextFloat() * 6.28f;

	private Fx(ClientLevel level, String sprite, double x, double y, double z) {
		super(level, x, y, z, Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.fromNamespaceAndPath("frostfall", sprite)));
		hasPhysics = false;
		friction = 1;
	}

	static void newTick() {
		alive = counting;
		counting = 0;
	}

	/** Room for optional particles such as snowfall; bursts may go a little over the limit. */
	static boolean room() {
		return alive < Features.PERFORMANCE.particles.get() * Climate.budget;
	}

	static Fx add(String sprite, double x, double y, double z, double vx, double vy, double vz, float size, int life, int rgb) {
		var mc = Minecraft.getInstance();
		Fx p = new Fx(mc.level, sprite, x, y, z);
		p.setParticleSpeed(vx, vy, vz);
		p.from = p.to = p.quadSize = size;
		p.lifetime = Math.max(1, life);
		p.setColor(Col.r(rgb), Col.g(rgb), Col.b(rgb));
		p.setAlpha(0);
		alive++;
		mc.particleEngine.add(p);
		return p;
	}

	Fx size(float start, float end) {
		from = quadSize = start;
		to = end;
		return this;
	}

	Fx alpha(float peak, float in, float out) {
		this.peak = peak;
		this.in = in;
		this.out = out;
		return this;
	}

	Fx motion(float gravity, float friction) {
		this.gravity = gravity;
		this.friction = friction;
		return this;
	}

	Fx spin(float speed) {
		spin = speed;
		roll = oRoll = random.nextFloat() * 6.28f;
		return this;
	}

	Fx sway(float amount) {
		sway = amount;
		return this;
	}

	Fx glow() {
		glowing = true;
		return this;
	}

	/** Lies on the ground, turned by yaw (radians). */
	Fx flat(float yaw) {
		flat = true;
		this.yaw = yaw;
		return this;
	}

	Fx landing() {
		floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
		return this;
	}

	@Override
	public void tick() {
		counting++;
		oRoll = roll;
		if (!landed) roll += spin;
		if (sway > 0 && !landed) {
			xd += Math.sin(age * 0.09 + phase) * sway;
			zd += Math.cos(age * 0.07 + phase) * sway;
		}
		super.tick();
		if (!Double.isNaN(floor) && !landed) {
			if (age % 8 == 0) landing();
			if (y <= floor + 0.03 && y > floor - 1.5) {
				landed = true;
				setPos(x, floor + 0.03, z);
				xd = yd = zd = gravity = 0;
				lifetime = Math.min(lifetime, age + 14);
			}
		}
	}

	@Override
	public float getQuadSize(float partial) {
		float t = Math.min((age + partial) / lifetime, 1), u = 1 - t;
		return from + (to - from) * (1 - u * u);
	}

	@Override
	protected void refresh(float partial, double distance) {
		float t = Math.min((age + partial) / lifetime, 1);
		// a flake right in front of the eye would cover half the screen
		float near = flat ? 1 : (float) Math.clamp((distance - 0.35) / 1.6, 0, 1);
		setAlpha(near * peak * Math.clamp(t / Math.max(in, 0.001f), 0, 1) * Math.clamp((1 - t) / Math.max(out, 0.001f), 0, 1));
	}

	@Override
	public FacingCameraMode getFacingCameraMode() {
		return flat ? this::ground : FacingCameraMode.LOOKAT_XYZ;
	}

	private void ground(Quaternionf q, Camera camera, float partial) {
		q.rotationY(-yaw).rotateX(-(float) Math.PI / 2);
	}
}
