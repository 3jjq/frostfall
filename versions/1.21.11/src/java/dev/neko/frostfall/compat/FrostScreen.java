package dev.neko.frostfall.compat;

import dev.neko.frostfall.gfx.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Base of all Frostfall screens; hides everything that differs between game versions. */
public abstract class FrostScreen extends Screen {
	private GuiGraphics graphics;
	private long last;

	protected FrostScreen(String title) {
		super(Component.literal(title));
	}

	protected abstract void draw(Canvas c, float mx, float my, float dt);

	protected boolean click(float mx, float my, int button) {
		return false;
	}

	protected void release(float mx, float my) {
	}

	protected void scroll(float mx, float my, float amount) {
	}

	protected boolean key(int key) {
		return false;
	}

	protected void type(String text) {
	}

	/** Draws the player with all cosmetics, looking at the mouse. */
	protected void player(Canvas c, float x, float y, float w, float h, float size, float mx, float my) {
		var player = Minecraft.getInstance().player;
		if (player == null) return;
		c.flush();
		var a = c.toScreen(x, y);
		var b = c.toScreen(x + w, y + h);
		var s = c.toScreen(x, y + size);
		InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, (int) a.x, (int) a.y, (int) b.x, (int) b.y, (int) (s.y - a.y), 0.0625F, mx, my, player);
	}

	@Override
	public final void render(GuiGraphics g, int mx, int my, float delta) {
		graphics = g;
		long now = System.nanoTime();
		float dt = last == 0 ? 0 : Math.min((now - last) / 1e9f, 0.1f);
		last = now;
		var window = Minecraft.getInstance().getWindow();
		var mouse = Minecraft.getInstance().mouseHandler;
		Canvas c = Surface.canvas(g);
		draw(c, (float) mouse.getScaledXPos(window), (float) mouse.getScaledYPos(window), dt);
		c.flush();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
		// every screen paints its own backdrop
	}

	@Override
	public final boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		return click((float) e.x(), (float) e.y(), e.button());
	}

	@Override
	public final boolean mouseReleased(MouseButtonEvent e) {
		release((float) e.x(), (float) e.y());
		return true;
	}

	@Override
	public final boolean mouseScrolled(double mx, double my, double dx, double dy) {
		scroll((float) mx, (float) my, (float) dy);
		return true;
	}

	@Override
	public final boolean keyPressed(KeyEvent e) {
		return key(e.key()) || super.keyPressed(e);
	}

	@Override
	public final boolean charTyped(CharacterEvent e) {
		type(e.codepointAsString());
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
