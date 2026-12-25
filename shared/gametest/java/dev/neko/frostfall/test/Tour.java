package dev.neko.frostfall.test;

import dev.neko.frostfall.compat.Game;
import dev.neko.frostfall.config.Config;
import dev.neko.frostfall.config.Feature;
import dev.neko.frostfall.config.Features;
import dev.neko.frostfall.config.Preset;
import dev.neko.frostfall.menu.WinterMenu;
import dev.neko.frostfall.ui.ClickGui;
import dev.neko.frostfall.ui.HudEditor;
import dev.neko.frostfall.world.Climate;
import java.time.LocalDate;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;

/** Visits every screen and effect, checks the logic behind them and takes a screenshot of each. */
public final class Tour implements FabricClientGameTest {
	private ClientGameTestContext ctx;
	private int shot;
	private static final String PARTS = System.getProperty("frostfall.tour", "");

	private static boolean wants(String part) {
		return PARTS.isEmpty() || List.of(PARTS.split(",")).contains(part);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		ctx = context;
		ctx.runOnClient(mc -> logic());
		ctx.runOnClient(mc -> mc.options.guiScale().set(2));
		ctx.getInput().resizeWindow(1600, 900);
		ctx.runOnClient(mc -> {
			mc.options.pauseOnLostFocus = false;
			Game.open(new TitleScreen());
		});
		check(ctx.computeOnClient(mc -> Game.screen() instanceof WinterMenu), "winter menu replaces the title screen");
		// -Ptour=menus,walk,cosmetics,fight,screens,fps runs only some parts
		if (wants("menus")) menus();
		if (PARTS.isEmpty() || !PARTS.equals("menus")) world();
		ctx.runOnClient(mc -> {
			Features.MAIN_MENU.enabled.on = false;
			Game.open(new TitleScreen());
		});
	}

	private static void check(boolean ok, String what) {
		if (!ok) throw new AssertionError("Failed: " + what);
	}

	private static void logic() {
		var advent = Features.ADVENT;
		check(advent.lastDoor(LocalDate.of(2026, 11, 30)) == 0, "no door in November");
		check(advent.lastDoor(LocalDate.of(2026, 12, 7)) == 7, "seven doors on 7 December");
		check(advent.lastDoor(LocalDate.of(2026, 12, 31)) == 24, "all doors after Christmas Eve");
		check(advent.lastDoor(LocalDate.of(2027, 1, 6)) == 24 && advent.lastDoor(LocalDate.of(2027, 1, 7)) == 0, "doors close after 6 January");
		for (int d = 1; d <= 24; d++) check(advent.reward(d) != null, "door " + d + " has a reward");
		check(!Features.HITS.style.unlocked(2), "locked before the door is open");
		Features.HITS.style.set(2);
		check(Features.HITS.style.get() == 0, "a locked choice falls back to the first");
		advent.unlockAll = true;
		check(Features.HITS.style.get() == 2, "unlock all opens it");
		advent.unlockAll = false;
		Features.HITS.reset();

		Features.SNOWFALL.density.set(33);
		Features.SNOWFALL.color.argb = 0xFF123456;
		var saved = Config.toJson();
		for (Feature f : Features.ALL) f.reset();
		check(Features.SNOWFALL.density.getInt() == 14, "reset");
		Config.fromJson(saved);
		check(Features.SNOWFALL.density.getInt() == 33 && Features.SNOWFALL.color.argb == 0xFF123456, "settings survive saving");
		saved.getAsJsonObject("snowfall").addProperty("density", "nonsense");
		saved.getAsJsonObject("snowfall").addProperty("radius", 9999);
		Config.fromJson(saved);
		check(Features.SNOWFALL.density.getInt() == 33 && Features.SNOWFALL.radius.getInt() == 32, "bad values are ignored or clamped");
		for (Feature f : Features.ALL) f.reset();
		for (Preset p : Preset.values()) {
			p.apply();
			check(p.active(), "preset " + p + " recognises itself");
		}
		Preset.BALANCED.apply();
		check(Config.toJson().equals(defaults()), "balanced equals the defaults");
	}

	private static com.google.gson.JsonObject defaults() {
		for (Feature f : Features.ALL) f.reset();
		return Config.toJson();
	}

	/** Lets real time pass, because animations follow the clock and not the ticks. */
	private void rest(double seconds) {
		long end = System.nanoTime() + (long) (seconds * 1e9);
		while (System.nanoTime() < end) {
			ctx.waitTick();
			ctx.runOnClient(mc -> java.util.concurrent.locks.LockSupport.parkNanos(20_000_000));
		}
	}

	private void mouse(double x, double y) {
		ctx.getInput().setCursorPos(x * 1600, y * 900);
	}

	private void shot(String name) {
		ctx.takeScreenshot(String.format("%02d-%s", ++shot, name));
	}

	private void gui(String page, Feature feature, String name) {
		ctx.runOnClient(mc -> Game.open(new ClickGui(null).at(page, feature)));
		rest(1.6);
		shot(name);
	}

	private void menus() {
		mouse(0.75, 0.3);
		rest(5);
		shot("main-menu");
		mouse(0.17, 0.52);
		rest(1);
		shot("main-menu-hover");
		ctx.runOnClient(mc -> Game.open(Game.options(new TitleScreen())));
		mouse(0.9, 0.2);
		rest(6);
		shot("options");
		gui("Home", null, "gui-home-menu");
	}

	private void world() {
		try (TestSingleplayerContext game = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> {
			s.setSeed("frostfall");
			s.setAllowCommands(true);
			s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			var server = game.getServer();
			BlockPos snow = server.computeOnServer(s -> {
				var hit = s.overworld().findClosestBiome3d(h -> h.is(Biomes.SNOWY_TAIGA), new BlockPos(0, 80, 0), 6400, 32, 64);
				return hit == null ? new BlockPos(0, 80, 0) : hit.getFirst();
			});
			server.runCommand("time set 12300");
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("weather clear 999999");
			server.runCommand("execute positioned " + snow.getX() + " 100 " + snow.getZ() + " run spreadplayers ~ ~ 0 6 false @a");
			ctx.waitTicks(20);
			ctx.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 1200);
			mouse(0.5, 0.5);
			ctx.runOnClient(mc -> {
				Game.open(null);
				mc.player.setYRot(30);
				mc.player.setXRot(6);
			});
			rest(7);
			check(ctx.computeOnClient(mc -> Climate.cold), "snowy biome is cold, was in " + Climate.biome + " at " + ctx.computeOnClient(mc -> mc.player.blockPosition()));
			shot("world");
			if (wants("walk")) walk();
			if (wants("cosmetics")) cosmetics();
			if (wants("fight")) fight(game);
			if (wants("screens")) screens();
			if (wants("fps")) performance();
		}
	}

	private void walk() {
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.getInput().holdKey(o -> o.keySprint);
		rest(1.6);
		shot("running");
		ctx.getInput().releaseKey(o -> o.keySprint);
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.runOnClient(mc -> {
			mc.player.setYRot(mc.player.getYRot() + 180);
			mc.player.setXRot(38);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		rest(1);
		shot("footprints");
		ctx.runOnClient(mc -> mc.player.setXRot(8));
	}

	private void cosmetics() {
		ctx.runOnClient(mc -> {
			Features.ADVENT.unlockAll = true;
			Features.WINGS.enabled.on = true;
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		rest(1.2);
		shot("cosmetics-front");
		String[] names = {"santa", "elf", "beanie", "crown"};
		for (int i = 0; i < 4; i++) {
			int style = i;
			ctx.runOnClient(mc -> {
				Features.HAT.style.set(style);
				Features.SCARF.pattern.set(style + 1);
				Features.WINGS.style.set(Math.min(style, 2));
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			rest(0.8);
			shot("cosmetics-" + names[i]);
		}
		ctx.runOnClient(mc -> {
			Features.HAT.reset();
			Features.SCARF.reset();
			Features.WINGS.reset();
			Features.AURA.enabled.on = true;
		});
		rest(2);
		shot("aura");
		ctx.runOnClient(mc -> {
			Features.AURA.reset();
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
	}

	private void fight(TestSingleplayerContext game) {
		String[] hits = {"snowburst", "baubles", "stars", "gifts", "canes"};
		for (int i = 0; i < 3; i++) {
			int style = i;
			ctx.runOnClient(mc -> {
				Features.ADVENT.unlockAll = true;
				Features.HITS.style.set(style == 0 ? 0 : style == 1 ? 3 : 2);
				Features.KILLS.style.set(style);
			});
			game.getServer().runCommand("execute as @p at @s rotated ~ 0 run summon pig ^ ^ ^2.6 {NoAI:1b,Tags:[\"frost\"]}");
			ctx.waitTicks(8);
			ctx.runOnClient(mc -> {
				mc.player.setXRot(16);
				for (var e : mc.level.entitiesForRendering())
					if (e instanceof net.minecraft.world.entity.LivingEntity && e != mc.player && e.distanceTo(mc.player) < 4) {
						mc.gameMode.attack(mc.player, e);
						break;
					}
			});
			ctx.waitTicks(5);
			shot("hit-" + hits[style == 0 ? 0 : style == 1 ? 3 : 2]);
			game.getServer().runCommand("kill @e[tag=frost]");
			ctx.waitTicks(style == 1 ? 38 : 9);
			shot("kill-" + style);
			ctx.waitTicks(60);
		}
		ctx.runOnClient(mc -> {
			Features.HITS.reset();
			Features.KILLS.reset();
			mc.player.setXRot(6);
		});
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("damage @p 18");
		rest(3);
		shot("low-health");
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("effect give @a instant_health 1 5");
		rest(2);
	}

	private void screens() {
		ctx.runOnClient(mc -> {
			Features.ADVENT.unlockAll = false;
			for (int d = 1; d <= 9; d++) Features.ADVENT.open(d);
			Features.WINGS.enabled.on = true;
		});
		mouse(0.62, 0.75);
		gui("Home", null, "gui-home");
		gui("Menus", null, "gui-menus");
		gui("World", Features.FROST, "gui-world");
		gui("Cosmetics", Features.HAT, "gui-cosmetics");
		gui("HUD", Features.LIGHTS, "gui-hud");
		gui("Festive", Features.HITS, "gui-festive");
		gui("Sound", null, "gui-sound");
		gui("Client", null, "gui-client");
		gui("Advent", null, "gui-advent");
		ctx.runOnClient(mc -> Game.open(new ClickGui(null).at("Home", null).find("snow")));
		rest(1.5);
		shot("gui-search");
		for (int theme : List.of(1, 2, 3, 4)) {
			ctx.runOnClient(mc -> Features.INTERFACE.theme.set(theme));
			gui("World", Features.SNOWFALL, "theme-" + theme);
		}
		ctx.runOnClient(mc -> {
			Features.INTERFACE.theme.set(0);
			Features.WIDGETS.forEach(w -> w.enabled.on = true);
			Game.open(new HudEditor(null));
		});
		mouse(0.05, 0.1);
		rest(1);
		shot("hud-editor");
		ctx.runOnClient(mc -> Game.open(new InventoryScreen(mc.player)));
		mouse(0.8, 0.4);
		rest(4);
		shot("inventory");
		ctx.runOnClient(mc -> {
			Game.open(null);
			mc.pauseGame(false);
		});
		rest(5);
		shot("pause");
		ctx.runOnClient(mc -> Game.open(null));
		rest(1);
		shot("hud");
	}

	/** Compares frame rates; only logged because they depend on the machine. */
	private void performance() {
		int[] fps = new int[3];
		for (int i = 0; i < 3; i++) {
			int run = i;
			ctx.runOnClient(mc -> {
				mc.options.enableVsync().set(false);
				mc.options.framerateLimit().set(260);
				if (run == 0) for (Feature f : Features.ALL) f.enabled.on = false;
				else {
					for (Feature f : Features.ALL) f.reset();
					(run == 1 ? Preset.LOW : Preset.HIGH).apply();
				}
			});
			long start = System.nanoTime();
			int sum = 0, n = 0;
			while (System.nanoTime() - start < 6e9) {
				ctx.waitTicks(1);
				if (System.nanoTime() - start > 3e9) {
					sum += ctx.computeOnClient(mc -> mc.getFps());
					n++;
				}
			}
			fps[i] = sum / Math.max(n, 1);
		}
		Config.LOG.info("FPS all off: {}, low: {}, high: {}", fps[0], fps[1], fps[2]);
	}
}
