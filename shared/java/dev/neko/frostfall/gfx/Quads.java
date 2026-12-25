package dev.neko.frostfall.gfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** A growable list of quads that is handed to the game as one single GUI element. */
public final class Quads {
	public enum Layer { UI, GLASS, SKY, FROST }

	private static final int FLOATS = 8;
	private static final int INTS = 5;

	public Layer layer;
	/** Clip rectangle in GUI pixels, or null. */
	public int[] clip;
	public float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
	private float[] f = new float[FLOATS * 256];
	private int[] n = new int[INTS * 256];
	private int count;
	private final Vector2f tmp = new Vector2f();

	public boolean isEmpty() {
		return count == 0;
	}

	void vertex(Matrix3x2f m, float x, float y, float param, float u, float v, int color, float hw, float hh, float radius, int kind, float nx, float ny, float nz) {
		int a = count * FLOATS, b = count * INTS;
		if (a + FLOATS > f.length) {
			f = Arrays.copyOf(f, f.length * 2);
			n = Arrays.copyOf(n, n.length * 2);
		}
		m.transformPosition(x, y, tmp);
		f[a] = tmp.x;
		f[a + 1] = tmp.y;
		f[a + 2] = param;
		f[a + 3] = u;
		f[a + 4] = v;
		f[a + 5] = nx;
		f[a + 6] = ny;
		f[a + 7] = nz;
		n[b] = color;
		n[b + 1] = Math.round(hw * 8);
		n[b + 2] = Math.round(hh * 8);
		n[b + 3] = Math.round(radius * 8);
		n[b + 4] = kind;
		count++;
		minX = Math.min(minX, tmp.x);
		minY = Math.min(minY, tmp.y);
		maxX = Math.max(maxX, tmp.x);
		maxY = Math.max(maxY, tmp.y);
	}

	public void build(VertexConsumer out) {
		for (int i = 0; i < count; i++) {
			int a = i * FLOATS, b = i * INTS;
			out.addVertex(f[a], f[a + 1], f[a + 2])
				.setColor(n[b])
				.setUv(f[a + 3], f[a + 4])
				.setUv1(n[b + 1], n[b + 2])
				.setUv2(n[b + 3], n[b + 4])
				.setNormal(f[a + 5], f[a + 6], f[a + 7]);
		}
	}
}
