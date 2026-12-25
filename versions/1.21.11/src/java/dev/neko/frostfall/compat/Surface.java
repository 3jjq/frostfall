package dev.neko.frostfall.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.gfx.Quads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;

/** Connects a {@link Canvas} to the game's GUI renderer. */
public final class Surface {
	private Surface() {
	}

	public static Canvas canvas(GuiGraphics g) {
		return new Canvas(g.guiWidth(), g.guiHeight(), quads -> submit(g, quads));
	}

	private static void submit(GuiGraphics g, Quads q) {
		TextureSetup texture = switch (q.layer) {
			case UI -> Glass.atlas();
			case GLASS -> Glass.backdrop();
			default -> TextureSetup.noTexture();
		};
		if (texture == null) return;
		ScreenRectangle clip = q.clip == null ? null : new ScreenRectangle(q.clip[0], q.clip[1], q.clip[2] - q.clip[0], q.clip[3] - q.clip[1]);
		int x = (int) Math.floor(q.minX), y = (int) Math.floor(q.minY);
		ScreenRectangle area = new ScreenRectangle(x, y, (int) Math.ceil(q.maxX) - x, (int) Math.ceil(q.maxY) - y);
		ScreenRectangle bounds = (clip != null ? clip : new ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight())).intersection(area);
		if (bounds != null) g.guiRenderState.submitGuiElement(new Element(q, Pipes.get(q.layer), texture, clip, bounds));
	}

	private record Element(Quads quads, RenderPipeline pipeline, TextureSetup textureSetup, ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer out) {
			quads.build(out);
		}
	}
}
