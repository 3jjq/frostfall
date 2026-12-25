package dev.neko.frostfall.mixin;

import dev.neko.frostfall.menu.WinterMenu;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
abstract class SetScreenMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen frostfall$winterMenu(Screen screen) {
		return WinterMenu.replace(screen);
	}
}
