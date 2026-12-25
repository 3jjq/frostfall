package dev.neko.frostfall.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;

/** The textures behind the shaders: the font atlas and a copy of the frame for frosted glass. */
public final class Glass {
	private static GpuTexture copy;
	private static GpuTextureView view;
	private static boolean wanted;

	private Glass() {
	}

	static TextureSetup atlas() {
		var texture = Minecraft.getInstance().getTextureManager().getTexture(Pipes.id("textures/gui/atlas.png"));
		return TextureSetup.singleTexture(texture.textureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
	}

	/** Asks for a fresh copy this frame. */
	static TextureSetup backdrop() {
		wanted = true;
		GpuTexture main = Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTexture();
		if (copy == null || copy.getWidth(0) != main.getWidth(0) || copy.getHeight(0) != main.getHeight(0)) {
			if (copy != null) {
				view.close();
				copy.close();
			}
			var device = RenderSystem.getDevice();
			copy = device.createTexture("Frostfall backdrop", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, main.getFormat(), main.getWidth(0), main.getHeight(0), 1, 1);
			view = device.createTextureView(copy);
		}
		return TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
	}

	/** Called right before the interface is drawn over the world. */
	public static void capture() {
		if (!wanted) return;
		wanted = false;
		GpuTexture main = Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTexture();
		if (copy.getWidth(0) != main.getWidth(0) || copy.getHeight(0) != main.getHeight(0)) return; // resized this very frame
		RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main, copy, 0, 0, 0, 0, 0, main.getWidth(0), main.getHeight(0));
	}
}
