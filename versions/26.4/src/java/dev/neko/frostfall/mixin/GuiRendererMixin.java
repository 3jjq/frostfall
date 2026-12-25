package dev.neko.frostfall.mixin;

import dev.neko.frostfall.compat.Glass;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void frostfall$copyWorld(CallbackInfo ci) {
		Glass.capture();
	}
}
