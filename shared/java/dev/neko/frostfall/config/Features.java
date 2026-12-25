package dev.neko.frostfall.config;

import dev.neko.frostfall.config.Feature.Category;
import dev.neko.frostfall.config.Setting.Pick;
import dev.neko.frostfall.config.Setting.Slider;
import dev.neko.frostfall.config.Setting.Tint;
import dev.neko.frostfall.config.Setting.Toggle;
import java.util.ArrayList;
import java.util.List;

/** Every feature with its settings. "Name@7" marks an option that waits behind advent door 7. */
public final class Features {
	public static final List<Feature> ALL = new ArrayList<>();

	private static final int WHITE = 0xFFFFFFFF, ICE = 0xFFBFE8FF;

	// ------------------------------------------------------------------ menus

	public static final class MenuSnow extends Feature {
		public final Slider amount = slider("amount", "Amount", "How many flakes fall", 150, 20, 500, 10, "");
		public final Slider speed = slider("speed", "Fall speed", "", 1, 0.2, 3, 0.05, "x");
		public final Slider wind = slider("wind", "Wind", "Gusts that push the snow sideways", 0.5, 0, 2, 0.05, "");
		public final Slider size = slider("size", "Flake size", "", 1, 0.4, 2.5, 0.05, "x");
		public final Slider depth = slider("depth", "Parallax", "How far the layers shift with your mouse", 0.6, 0, 1.5, 0.05, "");
		public final Slider push = slider("push", "Mouse push", "How strongly your mouse blows flakes away", 1, 0, 3, 0.1, "x");
		public final Pick style = pick("style", "Style", "", "Mixed", "Crystals", "Dots");
		public final Toggle piles = toggle("piles", "Pile up on buttons", "Hover or click a button to shake it off", true);
		public final Slider pileHeight = when(slider("pile_height", "Pile height", "", 7, 2, 16, 1, " px"), () -> piles.on);
		public final Toggle inventories = toggle("inventories", "In inventories too", "Also snows in chests and your inventory", true);
		public final Tint color = tint("color", "Color", "", 0xE6FFFFFF, true);

		private MenuSnow() {
			super(Category.MENUS, "menu_snow", "Menu Snow", "flake", "Layered snow on every menu", true);
		}
	}

	public static final class MainMenu extends Feature {
		public final Pick scene = pick("scene", "Sky", "", "Aurora night", "Rose dawn@5", "Polar twilight@12", "Ember night@21");
		public final Slider aurora = slider("aurora", "Aurora", "Brightness of the northern lights", 0.85, 0, 1, 0.05, "");
		public final Slider parallax = slider("parallax", "Parallax", "How far the scene shifts with your mouse", 1, 0, 2, 0.1, "x");
		public final Toggle detail = toggle("detail", "Fine detail", "Chimney smoke and full aurora", true);

		private MainMenu() {
			super(Category.MENUS, "main_menu", "Winter Main Menu", "home", "Animated sky, aurora and glowing buttons", true);
		}
	}

	// ------------------------------------------------------------------ world

	public static final class Snowfall extends Feature {
		public final Slider density = slider("density", "Density", "New flakes per tick", 14, 1, 60, 1, "");
		public final Slider radius = slider("radius", "Radius", "", 18, 6, 32, 1, " blocks");
		public final Slider speed = slider("speed", "Fall speed", "", 1, 0.3, 3, 0.05, "x");
		public final Slider wind = slider("wind", "Wind", "", 0.5, 0, 2, 0.05, "");
		public final Slider size = slider("size", "Flake size", "", 1, 0.4, 3, 0.05, "x");
		public final Pick style = pick("style", "Style", "", "Crystals", "Soft", "Sparkles@13");
		public final Toggle coldOnly = toggle("cold_only", "Only in cold biomes", "", false);
		public final Tint color = tint("color", "Color", "", WHITE, false);

		private Snowfall() {
			super(Category.WORLD, "snowfall", "Snowfall", "flake", "Gentle snow around you, stops under a roof", true);
		}
	}

	public static final class Trail extends Feature {
		public final Pick style = pick("style", "Style", "", "Powder", "Icy glitter", "Stardust@8");
		public final Slider amount = slider("amount", "Amount", "", 1, 0.2, 4, 0.1, "x");
		public final Toggle sprintOnly = toggle("sprint_only", "Only while sprinting", "", false);
		public final Tint color = tint("color", "Color", "", 0xFFE8F6FF, false);

		private Trail() {
			super(Category.WORLD, "trail", "Snow Trail", "spark", "Kicks up powder snow behind you", true);
		}
	}

	public static final class Footprints extends Feature {
		public final Slider lifetime = slider("lifetime", "Stay for", "", 12, 2, 60, 1, " s");
		public final Slider opacity = slider("opacity", "Opacity", "", 0.85, 0.1, 1, 0.05, "");
		public final Toggle patches = toggle("patches", "Frost patches", "Ice cracks spread around each step", true);
		public final Tint color = tint("color", "Color", "", ICE, false);

		private Footprints() {
			super(Category.WORLD, "footprints", "Frost Footprints", "foot", "Every step leaves an icy print", true);
		}
	}

	public static final class Breath extends Feature {
		public final Slider amount = slider("amount", "Amount", "", 1, 0.3, 3, 0.1, "x");
		public final Slider interval = slider("interval", "Every", "Sprinting makes you breathe faster", 3, 1, 8, 0.5, " s");
		public final Toggle others = toggle("others", "Other players too", "", true);
		public final Toggle everywhere = toggle("everywhere", "In every biome", "Normally only where it is cold", false);

		private Breath() {
			super(Category.WORLD, "breath", "Cold Breath", "breath", "Visible breath in cold biomes", true);
		}
	}

	public static final class FrostOverlay extends Feature {
		public final Toggle cold = toggle("cold", "In cold biomes", "", true);
		public final Slider coldAmount = when(slider("cold_amount", "Cold strength", "", 0.35, 0.1, 1, 0.05, ""), () -> cold.on);
		public final Toggle health = toggle("health", "At low health", "", true);
		public final Slider hearts = when(slider("hearts", "Starts at", "", 4, 1, 10, 0.5, " hearts"), () -> health.on);
		public final Slider healthAmount = when(slider("health_amount", "Low health strength", "", 0.85, 0.1, 1, 0.05, ""), () -> health.on);
		public final Tint color = tint("color", "Color", "", 0xF2D6F0FF, true);

		private FrostOverlay() {
			super(Category.WORLD, "frost", "Frost Overlay", "eye", "Ice creeps in from the screen edges", true);
		}
	}

	// ------------------------------------------------------------------ cosmetics

	public static final class Hat extends Feature {
		public final Pick style = pick("style", "Style", "", "Santa hat", "Elf hat@1", "Beanie@10", "Frost crown@20");
		public final Tint color = tint("color", "Color", "", 0xFFD42A36, false);
		public final Tint trim = tint("trim", "Trim", "", WHITE, false);
		public final Slider size = slider("size", "Size", "", 1, 0.8, 1.4, 0.02, "x");
		public final Slider bounce = slider("bounce", "Bounce", "How much the tip swings", 1, 0, 2, 0.1, "x");

		private Hat() {
			super(Category.COSMETICS, "hat", "Santa Hat", "hat", "A floppy hat with a swinging tip", true);
		}
	}

	public static final class Scarf extends Feature {
		public final Pick pattern = pick("pattern", "Pattern", "", "Knit", "Stripes", "Candy@2", "Nordic@6", "Checks@15", "Snow dots@19");
		public final Tint color = tint("color", "Color", "", 0xFFC92F3C, false);
		public final Slider length = slider("length", "Length", "", 1, 0.5, 2, 0.05, "x");
		public final Slider wind = slider("wind", "Flutter", "How much wind and movement lift it", 1, 0, 2, 0.1, "x");

		private Scarf() {
			super(Category.COSMETICS, "scarf", "Scarf", "scarf", "Cloth that streams behind you", true);
		}
	}

	public static final class Wings extends Feature {
		public final Pick style = pick("style", "Style", "", "Snow feathers", "Ice shards@11", "Aurora@24");
		public final Tint color = tint("color", "Color", "", 0xFFF2FAFF, false);
		public final Tint tip = tint("tip", "Tip color", "", 0xFF8CCBFF, false);
		public final Slider size = slider("size", "Size", "", 1, 0.5, 1.6, 0.05, "x");
		public final Slider flap = slider("flap", "Flap speed", "", 1, 0.2, 2.5, 0.1, "x");

		private Wings() {
			super(Category.COSMETICS, "wings", "Snowy Wings", "wing", "They spread when you jump or fall", false);
		}
	}

	public static final class Aura extends Feature {
		public final Pick style = pick("style", "Style", "", "Drift", "Comet@23");
		public final Slider speed = slider("speed", "Speed", "", 1, 0.2, 3, 0.1, "x");
		public final Slider amount = slider("amount", "Amount", "", 1, 0.3, 3, 0.1, "x");
		public final Tint color = tint("color", "Color", "", 0xFFCFEFFF, false);

		private Aura() {
			super(Category.COSMETICS, "aura", "Snow Aura", "spark", "Flakes that circle around you", false);
		}
	}

	// ------------------------------------------------------------------ hud

	public static final class Lights extends Feature {
		public final Pick palette = pick("palette", "Colors", "", "Classic", "Ice", "Warm white", "Candy@4", "Aurora@16");
		public final Pick animation = pick("animation", "Animation", "", "Twinkle", "Wave", "Chase", "Steady", "Party@9");
		public final Slider speed = slider("speed", "Speed", "", 1, 0.2, 4, 0.1, "x");
		public final Slider brightness = slider("brightness", "Glow", "", 0.85, 0.1, 1, 0.05, "");
		public final Slider size = slider("size", "Bulb size", "", 1, 0.6, 2, 0.05, "x");
		public final Toggle greenery = toggle("greenery", "Pine garland", "", true);
		public final Toggle hotbar = toggle("hotbar", "Around the hotbar", "", true);
		public final Toggle snow = when(toggle("snow", "Snow on the hotbar", "", true), () -> hotbar.on);
		public final Toggle top = toggle("top", "Along the top", "", true);
		public final Slider sag = slider("sag", "Sag", "How deep the garland hangs", 1, 0, 2, 0.1, "x");

		private Lights() {
			super(Category.HUD, "lights", "Lights & Garlands", "bulb", "Christmas lights around your HUD", true);
		}
	}

	/** A small panel that can be placed freely in the HUD editor. Position is a fraction of the free space. */
	public static class Widget extends Feature {
		public final Slider x, y;
		public final Slider scale = slider("scale", "Scale", "", 1, 0.5, 2.5, 0.05, "x");
		public final Toggle background = toggle("background", "Glass background", "", true);

		private Widget(String id, String name, String icon, String description, boolean on, double x, double y) {
			super(Category.HUD, id, name, icon, description, on);
			this.x = when(slider("x", "X", "", x, 0, 1, 0.0005, ""), () -> false);
			this.y = when(slider("y", "Y", "", y, 0, 1, 0.0005, ""), () -> false);
		}
	}

	// ------------------------------------------------------------------ festive

	public static final class Hits extends Feature {
		public final Pick style = pick("style", "Style", "", "Snowburst", "Baubles", "Stars@3", "Gifts@7", "Candy canes@14");
		public final Slider amount = slider("amount", "Amount", "", 1, 0.2, 4, 0.1, "x");
		public final Toggle ring = toggle("ring", "Frost ring", "A shockwave on every hit", true);
		public final Tint color = tint("color", "Snow color", "", 0xFFDDF3FF, false);

		private Hits() {
			super(Category.FESTIVE, "hits", "Hit Particles", "spark", "A festive burst when you hit something", true);
		}
	}

	public static final class Kills extends Feature {
		public final Pick style = pick("style", "Style", "", "Frost nova", "Light tree@17", "Gift burst@22");
		public final Slider amount = slider("amount", "Amount", "", 1, 0.2, 3, 0.1, "x");
		public final Toggle players = toggle("players_only", "Players only", "", false);

		private Kills() {
			super(Category.FESTIVE, "kills", "Kill Effects", "sword", "A small show when your target falls", true);
		}
	}

	// ------------------------------------------------------------------ sound

	public static final class Ambience extends Feature {
		public final Slider wind = slider("wind", "Winter wind", "", 0.4, 0, 1, 0.05, "");
		public final Slider chimes = slider("chimes", "Distant chimes", "Now and then, a few soft notes", 0.5, 0, 1, 0.05, "");
		public final Toggle coldOnly = toggle("cold_only", "Only in cold biomes", "", true);

		private Ambience() {
			super(Category.SOUND, "ambience", "Ambience", "breath", "Soft wind and chimes outdoors", true);
		}
	}

	public static final class Jingles extends Feature {
		public final Slider menu = slider("menu", "Menu music", "Music box on the main menu", 0.5, 0, 1, 0.05, "");
		public final Slider kill = slider("kill", "Kill jingle", "", 0.5, 0, 1, 0.05, "");
		public final Slider hit = slider("hit", "Hit bell", "", 0.25, 0, 1, 0.05, "");
		public final Slider ui = slider("ui", "Interface", "Clicks and doors in this menu", 0.4, 0, 1, 0.05, "");

		private Jingles() {
			super(Category.SOUND, "jingles", "Jingles", "note", "Original melodies, made for Frostfall", true);
		}
	}

	// ------------------------------------------------------------------ client

	public static final class Interface extends Feature {
		public final Pick theme = pick("theme", "Theme", "", "Glacier", "Borealis", "Candy cane", "Royal frost", "Evergreen", "Gingerbread@18");
		public final Slider blur = slider("blur", "Glass blur", "0 turns the blur shader off", 26, 0, 60, 1, " px");
		public final Slider glow = slider("glow", "Glow", "", 1, 0, 1.5, 0.05, "x");
		public final Slider motion = slider("motion", "Animation speed", "", 1, 0.5, 3, 0.1, "x");
		public final Slider scale = slider("scale", "Menu size", "", 1, 0.7, 1.3, 0.05, "x");
		public final Toggle snow = toggle("snow", "Snow on this window", "Drag the window to shake it off", true);

		private Interface() {
			super(Category.CLIENT, "interface", "Interface", "palette", "Theme, blur and animations", true, false);
		}
	}

	public static final class Performance extends Feature {
		public final Slider particles = slider("particles", "Particle limit", "Most Frostfall particles alive at once", 1600, 100, 6000, 100, "");
		public final Toggle adaptive = toggle("adaptive", "Adapt to FPS", "Fewer particles while your FPS are low", true);
		public final Slider fps = when(slider("fps", "Keep at least", "", 50, 20, 144, 1, " FPS"), () -> adaptive.on);

		private Performance() {
			super(Category.CLIENT, "performance", "Performance", "power", "Keeps the game smooth", true, false);
		}
	}

	public static final MenuSnow MENU_SNOW = new MenuSnow();
	public static final MainMenu MAIN_MENU = new MainMenu();
	public static final Snowfall SNOWFALL = new Snowfall();
	public static final Trail TRAIL = new Trail();
	public static final Footprints FOOTPRINTS = new Footprints();
	public static final Breath BREATH = new Breath();
	public static final FrostOverlay FROST = new FrostOverlay();
	public static final Hat HAT = new Hat();
	public static final Scarf SCARF = new Scarf();
	public static final Wings WINGS = new Wings();
	public static final Aura AURA = new Aura();
	public static final Lights LIGHTS = new Lights();
	public static final Widget COUNTDOWN = new Widget("countdown", "Countdown", "gift", "Days until Christmas Eve", true, 0.01, 0.06);
	public static final Widget THERMOMETER = new Widget("thermometer", "Thermometer", "thermo", "How cold your biome feels", true, 0.01, 0.17);
	public static final Widget CLOCK = new Widget("clock", "Clock & FPS", "clock", "Local time and frame rate", false, 0.01, 0.28);
	public static final Widget GLOBE = new Widget("globe", "Snow Globe", "globe", "A tiny globe that shakes when you turn", false, 0.99, 0.75);
	public static final Hits HITS = new Hits();
	public static final Kills KILLS = new Kills();
	public static final Ambience AMBIENCE = new Ambience();
	public static final Jingles JINGLES = new Jingles();
	public static final Interface INTERFACE = new Interface();
	public static final Performance PERFORMANCE = new Performance();
	public static final Advent ADVENT = new Advent();

	public static final List<Widget> WIDGETS = List.of(COUNTDOWN, THERMOMETER, CLOCK, GLOBE);

	private Features() {
	}

	public static List<Feature> in(Category c) {
		return ALL.stream().filter(f -> f.category == c).toList();
	}
}
