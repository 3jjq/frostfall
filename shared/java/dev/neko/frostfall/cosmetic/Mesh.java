package dev.neko.frostfall.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Writes textured quads in model pixels. The texture has 4 x 4 cells of 16 pixels. */
final class Mesh {
	static final int FELT = 0, FLUFF = 1, KNIT = 2, STRIPES = 3, CANDY = 4, NORDIC = 5, CHECKS = 6, PLAIN = 7, FEATHER = 8, ICE = 9, DOTS = 10, FRINGE = 11;

	private final PoseStack.Pose pose;
	private final VertexConsumer out;
	private final int light;

	Mesh(PoseStack.Pose pose, VertexConsumer out, int light) {
		this.pose = pose;
		this.out = out;
		this.light = light;
	}

	private void vertex(Vector3f p, float u, float v, int color, Vector3f n) {
		out.addVertex(pose, p.x / 16, p.y / 16, p.z / 16).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
	}

	/** Corners in order: top left, top right, bottom right, bottom left. */
	void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int cell, float u0, float v0, float u1, float v1, int color) {
		Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(b).sub(d));
		if (n.lengthSquared() < 1e-8f) n.set(0, -1, 0);
		n.normalize();
		float x = cell % 4 * 0.25f, y = cell / 4 * 0.25f;
		// stay a little inside the cell, otherwise the neighbor bleeds in
		float l = x + 0.002f + u0 * 0.246f, r = x + 0.002f + u1 * 0.246f, t = y + 0.002f + v0 * 0.246f, m = y + 0.002f + v1 * 0.246f;
		vertex(a, l, t, color, n);
		vertex(b, r, t, color, n);
		vertex(c, r, m, color, n);
		vertex(d, l, m, color, n);
	}

	/** A flat leaf whose texture runs from the root to the tip. */
	void blade(Vector3f rootA, Vector3f tipA, Vector3f tipB, Vector3f rootB, int cell, int root, int tip) {
		Vector3f n = new Vector3f(tipB).sub(rootA).cross(new Vector3f(tipA).sub(rootB)).normalize();
		float x = cell % 4 * 0.25f + 0.002f, y = cell / 4 * 0.25f + 0.002f, s = 0.246f;
		vertex(rootA, x, y, root, n);
		vertex(tipA, x + s, y, tip, n);
		vertex(tipB, x + s, y + s, tip, n);
		vertex(rootB, x, y + s, root, n);
	}

	void box(float x0, float y0, float z0, float x1, float y1, float z1, int cell, int color) {
		Vector3f[] top = ring(new Vector3f((x0 + x1) / 2, y0, (z0 + z1) / 2), (x1 - x0) / 2, (z1 - z0) / 2, 0, 0);
		Vector3f[] low = ring(new Vector3f((x0 + x1) / 2, y1, (z0 + z1) / 2), (x1 - x0) / 2, (z1 - z0) / 2, 0, 0);
		tube(top, low, cell, 0, 1, color);
		quad(top[0], top[1], top[2], top[3], cell, 0, 0, 1, 1, color);
		quad(low[3], low[2], low[1], low[0], cell, 0, 0, 1, 1, color);
	}

	/** The four corners around a center, tilted by two angles. */
	static Vector3f[] ring(Vector3f center, float hx, float hz, float bendX, float bendZ) {
		Vector3f[] out = {new Vector3f(-hx, 0, hz), new Vector3f(hx, 0, hz), new Vector3f(hx, 0, -hz), new Vector3f(-hx, 0, -hz)};
		for (Vector3f v : out) v.rotateX(-bendZ).rotateZ(bendX).add(center);
		return out;
	}

	/** Four walls between two rings. */
	void tube(Vector3f[] top, Vector3f[] low, int cell, float v0, float v1, int color) {
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			quad(top[i], top[j], low[j], low[i], cell, 0, v0, 1, v1, color);
		}
	}
}
