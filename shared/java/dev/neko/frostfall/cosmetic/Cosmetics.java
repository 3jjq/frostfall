package dev.neko.frostfall.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.gfx.Col;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

/** Hat, scarf and wings on the local player. Nobody else can see them. */
public final class Cosmetics extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("frostfall", "textures/entity/cosmetics.png");
	private static final int FULL_BRIGHT = 0xF000F0;

	public Cosmetics(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack stack, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || state.id != mc.player.getId() || state.isInvisible || state.isSpectator) return;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float seconds = (mc.player.tickCount + partial) / 20;
		if (Features.HAT.on()) {
			stack.pushPose();
			getParentModel().head.translateAndRotate(stack);
			float s = Features.HAT.size.get() * (state.headEquipment.isEmpty() ? 1 : 1.14f);
			stack.scale(s, s, s);
			// scaling happens around the neck, so move the brim back onto the head
			stack.translate(0, (s - 1) * 0.42f / s, 0);
			int style = Features.HAT.style.get();
			if (style == 3) out.submitCustomGeometry(stack, RenderTypes.entityTranslucent(TEXTURE), (pose, vc) -> crown(new Mesh(pose, vc, FULL_BRIGHT), seconds));
			else out.submitCustomGeometry(stack, Game.cutout(TEXTURE), (pose, vc) -> hat(new Mesh(pose, vc, light), style, partial));
			stack.popPose();
		}
		stack.pushPose();
		getParentModel().body.translateAndRotate(stack);
		if (Features.SCARF.on()) out.submitCustomGeometry(stack, Game.cutout(TEXTURE), (pose, vc) -> scarf(new Mesh(pose, vc, light), partial));
		if (Features.WINGS.on() && !state.chestEquipment.is(Items.ELYTRA)) {
			int style = Features.WINGS.style.get();
			var type = style == 0 ? Game.cutout(TEXTURE) : RenderTypes.entityTranslucent(TEXTURE);
			out.submitCustomGeometry(stack, type, (pose, vc) -> wings(new Mesh(pose, vc, style == 0 ? light : FULL_BRIGHT), style, partial, seconds));
		}
		stack.popPose();
	}

	// ------------------------------------------------------------------ hat

	private static void hat(Mesh m, int style, float partial) {
		int color = Features.HAT.color.argb | 0xFF000000, trim = Features.HAT.trim.argb | 0xFF000000;
		float bx = Rig.mix(Rig.hatOld[0], Rig.hat[0], partial), bz = Rig.mix(Rig.hatOld[1], Rig.hat[1], partial);
		int cell = style == 0 ? Mesh.FELT : style == 1 ? Mesh.STRIPES : Mesh.KNIT;
		// style: segment count, segment height, bend per segment, base size
		int n = style == 2 ? 3 : 6;
		float step = style == 0 ? 1.75f : style == 1 ? 2.15f : 1.35f, bend = style == 0 ? 0.42f : style == 1 ? 0.13f : 0.02f, base = 4.35f;

		float brim = style == 2 ? 2.6f : 2.2f;
		m.box(-4.75f, -8.1f, -4.75f, 4.75f, -8.1f + brim, 4.75f, style == 2 ? Mesh.KNIT : Mesh.FLUFF, trim);

		Vector3f at = new Vector3f(0, -8f, 0);
		float ax = 0, az = 0;
		Vector3f[] last = Mesh.ring(at, base, base, 0, 0);
		for (int i = 1; i <= n; i++) {
			// the tip bends much more than the base
			float give = bend * (0.35f + 1.3f * i / n);
			ax += bx * give;
			az += bz * give;
			at.add(new Vector3f(0, -step, 0).rotateX(-az).rotateZ(ax));
			float t = i / (float) n, size = style == 2 ? base * (float) Math.sqrt(Math.max(1 - t * t * 0.86f, 0.05f)) : base * (1 - t * 0.80f);
			Vector3f[] ring = Mesh.ring(at, size, size, ax, az);
			m.tube(ring, last, cell, 1 - t, 1 - (i - 1) / (float) n, color);
			last = ring;
		}
		m.quad(last[0], last[1], last[2], last[3], cell, 0, 0, 0.3f, 0.3f, color);
		at.add(new Vector3f(0, -1.1f, 0).rotateX(-az).rotateZ(ax));
		float r = style == 1 ? 1.1f : 1.5f;
		m.box(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r, style == 1 ? Mesh.PLAIN : Mesh.FLUFF, style == 1 ? 0xFFFFC94D : trim);
	}

	private static void crown(Mesh m, float seconds) {
		int color = Features.HAT.trim.argb;
		for (int i = 0; i < 12; i++) {
			double a = i * Math.PI / 6;
			float high = i % 3 == 0 ? 5.6f : i % 3 == 1 ? 3.4f : 4.2f, w = 1.35f, r = 5.1f;
			float cx = (float) Math.cos(a) * r, cz = (float) Math.sin(a) * r, tx = (float) -Math.sin(a) * w, tz = (float) Math.cos(a) * w;
			float lift = 0.25f * (float) Math.sin(seconds * 2 + i);
			int glow = Col.argb(0.78f + 0.16f * (float) Math.sin(seconds * 3 + i * 1.3), Col.mix(0xFF9FDBFF, color, 0.45f));
			float y = -6.4f + lift, top = y - high;
			m.blade(new Vector3f(cx - tx, y, cz - tz), new Vector3f(cx * 1.12f - tx, top, cz * 1.12f - tz), new Vector3f(cx * 1.12f + tx, top, cz * 1.12f + tz), new Vector3f(cx + tx, y, cz + tz), Mesh.ICE, glow, glow);
		}
		m.box(-4.9f, -7, -4.9f, 4.9f, -6.2f, 4.9f, Mesh.PLAIN, Col.argb(0.8f, 0xCDEEFF));
	}

	// ------------------------------------------------------------------ scarf

	private static void scarf(Mesh m, float partial) {
		int pattern = switch (Features.SCARF.pattern.get()) {
			case 1 -> Mesh.STRIPES;
			case 2 -> Mesh.CANDY;
			case 3 -> Mesh.NORDIC;
			case 4 -> Mesh.CHECKS;
			case 5 -> Mesh.DOTS;
			default -> Mesh.KNIT;
		};
		int color = Features.SCARF.color.argb | 0xFF000000, shade = Col.mix(color, 0xFF000000, 0.16f);
		m.box(-4.6f, -0.7f, -2.75f, 4.6f, 1.2f, 2.75f, pattern, color);
		m.box(-4.35f, 0.7f, -3.0f, 4.35f, 2.3f, 3.0f, pattern, shade);
		m.box(1.2f, 0.1f, 2.4f, 4.1f, 2.7f, 3.5f, pattern, color);
		for (int t = 0; t < 2; t++) {
			Vector3f left = null, right = null;
			for (int i = 0; i < Rig.LINKS; i++) {
				Vector3f p = new Vector3f(Rig.tailOld[t][i]).lerp(Rig.tail[t][i], partial);
				Vector3f next = new Vector3f(Rig.tailOld[t][Math.min(i + 1, Rig.LINKS - 1)]).lerp(Rig.tail[t][Math.min(i + 1, Rig.LINKS - 1)], partial);
				Vector3f before = new Vector3f(Rig.tailOld[t][Math.max(i - 1, 0)]).lerp(Rig.tail[t][Math.max(i - 1, 0)], partial);
				// width stays sideways, but follows the cloth when it swings to the side
				Vector3f along = next.sub(before), side = along.cross(new Vector3f(0, 0, 1));
				if (side.lengthSquared() < 0.01f || Math.abs(side.x) < 0.1f) side.set(1, 0, 0);
				side.normalize(1.45f);
				if (side.x < 0) side.negate();
				Vector3f l = new Vector3f(p).sub(side), r = new Vector3f(p).add(side);
				if (left != null) {
					boolean end = i == Rig.LINKS - 1;
					float v = (i - 1) % 2 * 0.5f;
					int tone = t == 0 ? shade : color;
					m.quad(left, right, r, l, end ? Mesh.FRINGE : pattern, 0, end ? 0 : v, 1, end ? 1 : v + 0.5f, tone);
				}
				left = l;
				right = r;
			}
		}
	}

	// ------------------------------------------------------------------ wings

	private static void wings(Mesh m, int style, float partial, float seconds) {
		var w = Features.WINGS;
		float open = Rig.mix(Rig.spreadOld, Rig.spread, partial), beat = (float) Math.sin(Rig.mix(Rig.flapOld, Rig.flap, partial));
		int root = w.color.argb | 0xFF000000, tip = w.tip.argb | 0xFF000000;
		for (int side = -1; side <= 1; side += 2) {
			// swing backwards when folded, sideways when open
			float swing = 1.25f - 0.95f * open + beat * (0.10f + 0.28f * open);
			for (int row = style == 1 ? 1 : 2; row >= 0; row--) {
				int n = style == 1 ? 6 : 8 - row;
				for (int i = 0; i < n; i++) {
					float t = i / (n - 1f);
					// fan from almost straight up to hanging down
					float angle = Rig.mix(0.35f, 0.95f, open) - t * Rig.mix(1.05f, 1.75f, open) + beat * 0.10f * (1 - t);
					float len = (style == 1 ? 13.5f : 14.5f) * (1 - 0.42f * t) * (1 - 0.27f * row) * w.size.get();
					float half = (style == 1 ? 1.5f : 1.7f) * w.size.get();
					Vector3f dir = new Vector3f((float) Math.cos(angle), (float) -Math.sin(angle), 0), across = new Vector3f(dir.y, -dir.x, 0).mul(half);
					Vector3f start = new Vector3f(0.6f + 1.3f * t, 3.0f + 2.6f * t, 0.10f * row + 0.02f * i), end = new Vector3f(dir).mul(len).add(start);
					Vector3f a = new Vector3f(end).add(across), b = new Vector3f(end).sub(across), c = new Vector3f(start).sub(across), d = new Vector3f(start).add(across);
					for (Vector3f v : new Vector3f[] {a, b, c, d}) {
						v.rotateY(-swing);
						v.x = (v.x + 0.9f) * side;
						v.z += 2.35f;
					}
					int near = root, far = Col.mix(root, tip, 0.35f + 0.65f * (1 - row / 2f));
					int cell = Mesh.FEATHER;
					if (style == 1) {
						cell = Mesh.ICE;
						near = Col.argb(0.92f, root);
						far = Col.argb(0.80f + 0.15f * (float) Math.sin(seconds * 2 + i), Col.mix(root, tip, 0.7f));
					} else if (style == 2) {
						float hue = 0.42f + 0.34f * (0.5f + 0.5f * (float) Math.sin(seconds * 0.9f - i * 0.45f + row));
						near = Col.argb(0.70f, Col.hsv(hue, 0.55f, 1));
						far = Col.argb(0.30f, Col.hsv(hue + 0.12f, 0.75f, 1));
					}
					m.blade(d, a, b, c, cell, near, far);
				}
			}
		}
	}
}
