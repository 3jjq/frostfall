package dev.neko.frostfall.config;

/** One-click bundles that trade looks for speed. Colors, styles and positions stay untouched. */
public enum Preset {
	LOW("Low", "power", "Best FPS") {
		@Override void set() {
			menus(50, false, 0);
			world(3, 10, 0.5, 300, 60);
			Features.FOOTPRINTS.patches.on = false;
			Features.FOOTPRINTS.lifetime.set(5);
			Features.LIGHTS.greenery.on = false;
		}
	},
	BALANCED("Balanced", "flake", "The way it is meant") {
		@Override void set() {
			menus(150, true, 26);
			world(14, 18, 1, 1600, 50);
			details();
		}
	},
	HIGH("High", "star", "More of everything") {
		@Override void set() {
			menus(260, true, 34);
			world(28, 22, 1.6, 3200, 40);
			details();
		}
	},
	BLIZZARD("Blizzard", "breath", "You asked for snow") {
		@Override void set() {
			menus(480, true, 40);
			world(60, 24, 2.4, 6000, 30);
			details();
			Features.MENU_SNOW.wind.set(1.8);
			Features.SNOWFALL.wind.set(1.8);
			Features.SNOWFALL.speed.set(1.8);
		}
	};

	public final String title, icon, hint;

	Preset(String title, String icon, String hint) {
		this.title = title;
		this.icon = icon;
		this.hint = hint;
	}

	abstract void set();

	public void apply() {
		Features.MENU_SNOW.wind.reset();
		Features.SNOWFALL.wind.reset();
		Features.SNOWFALL.speed.reset();
		set();
	}

	/** True when the current settings match this preset. */
	public boolean active() {
		var before = Config.toJson();
		apply();
		boolean same = Config.toJson().equals(before);
		if (!same) Config.fromJson(before);
		return same;
	}

	private static void menus(int flakes, boolean detail, int blur) {
		Features.MENU_SNOW.amount.set(flakes);
		Features.MAIN_MENU.detail.on = detail;
		Features.INTERFACE.blur.set(blur);
	}

	private static void world(int density, int radius, double amount, int limit, int fps) {
		Features.SNOWFALL.density.set(density);
		Features.SNOWFALL.radius.set(radius);
		Features.TRAIL.amount.set(amount);
		Features.HITS.amount.set(amount);
		Features.KILLS.amount.set(amount);
		Features.PERFORMANCE.particles.set(limit);
		Features.PERFORMANCE.fps.set(fps);
	}

	private static void details() {
		Features.FOOTPRINTS.patches.on = true;
		Features.FOOTPRINTS.lifetime.reset();
		Features.LIGHTS.greenery.on = true;
	}
}
