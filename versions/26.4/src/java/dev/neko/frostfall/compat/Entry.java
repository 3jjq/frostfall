package dev.neko.frostfall.compat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.neko.frostfall.Frostfall;
import dev.neko.frostfall.cosmetic.Cosmetics;
import dev.neko.frostfall.gfx.Canvas;
import dev.neko.frostfall.hud.Hud;
import dev.neko.frostfall.menu.MenuSnow;
import dev.neko.frostfall.ui.ClickGui;
import dev.neko.frostfall.world.Festive;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionResult;

/** Registers everything with Fabric. */
public final class Entry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Frostfall.init();
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.frostfall.open", InputConstants.KEY_RSHIFT, KeyMapping.Category.register(Pipes.id("main"))));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (open.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGui(null));
			Frostfall.tick(mc);
		});
		HudElementRegistry.addFirst(Pipes.id("frost"), g -> {
			Canvas c = Surface.canvas(g);
			Hud.drawFrost(c);
			c.flush();
		});
		// not addLast: that runs with the subtitles, after screens and toasts
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Pipes.id("hud"), g -> {
			Canvas c = Surface.canvas(g);
			Hud.draw(c);
			c.flush();
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof FrostScreen || !MenuSnow.wants(screen)) return;
			MenuSnow.opened();
			ScreenEvents.afterBackground(screen).register((s, g) -> {
				Canvas c = Surface.canvas(g);
				MenuSnow.behind(c, s, Screens.getWidgets(s), g.mouseX(), g.mouseY());
				c.flush();
			});
			ScreenEvents.afterExtract(screen).register((s, g) -> {
				Canvas c = Surface.canvas(g);
				MenuSnow.front(c, s);
				c.flush();
			});
		});
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new Cosmetics(avatar));
		});
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide()) Festive.hit(target);
			return InteractionResult.PASS;
		});
	}
}
