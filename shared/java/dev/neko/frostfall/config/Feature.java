package dev.neko.frostfall.config;

import com.google.gson.JsonObject;
import dev.neko.frostfall.config.Setting.Pick;
import dev.neko.frostfall.config.Setting.Slider;
import dev.neko.frostfall.config.Setting.Tint;
import dev.neko.frostfall.config.Setting.Toggle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A switchable part of the mod together with its settings. */
public class Feature {
	public enum Category {
		MENUS("Menus", "menu"), WORLD("World", "world"), COSMETICS("Cosmetics", "hat"), HUD("HUD", "hud"),
		FESTIVE("Festive", "sword"), SOUND("Sound", "note"), CLIENT("Client", "gear");

		public final String title, icon;

		Category(String title, String icon) {
			this.title = title;
			this.icon = icon;
		}
	}

	public final String id, name, description, icon;
	public final Category category;
	public final Toggle enabled;
	/** False for features that only hold settings and cannot be switched off. */
	public final boolean switchable;
	public final List<Setting> settings = new ArrayList<>();

	public Feature(Category category, String id, String name, String icon, String description, boolean on, boolean switchable) {
		this.category = category;
		this.id = id;
		this.name = name;
		this.icon = icon;
		this.description = description;
		this.switchable = switchable;
		this.enabled = new Toggle("enabled", "Enabled", "", on);
		Features.ALL.add(this);
	}

	public Feature(Category category, String id, String name, String icon, String description, boolean on) {
		this(category, id, name, icon, description, on, true);
	}

	public boolean on() {
		return enabled.on;
	}

	private <T extends Setting> T add(T s) {
		settings.add(s);
		return s;
	}

	protected Toggle toggle(String id, String name, String hint, boolean def) {
		return add(new Toggle(id, name, hint, def));
	}

	protected Slider slider(String id, String name, String hint, double def, double min, double max, double step, String unit) {
		return add(new Slider(id, name, hint, def, min, max, step, unit));
	}

	protected Tint tint(String id, String name, String hint, int def, boolean alpha) {
		return add(new Tint(id, name, hint, def, alpha));
	}

	/** Options written as "Name" or "Name@door". */
	protected Pick pick(String id, String name, String hint, String... options) {
		String[] names = new String[options.length];
		int[] doors = new int[options.length];
		for (int i = 0; i < options.length; i++) {
			String[] p = options[i].split("@");
			names[i] = p[0];
			doors[i] = p.length > 1 ? Integer.parseInt(p[1]) : 0;
		}
		return add(new Pick(id, name, hint, names, doors));
	}

	protected static <T extends Setting> T when(T s, BooleanSupplier visible) {
		s.visible = visible;
		return s;
	}

	public void reset() {
		enabled.reset();
		settings.forEach(Setting::reset);
	}

	public JsonObject save() {
		JsonObject o = new JsonObject();
		if (switchable) o.add("enabled", enabled.save());
		for (Setting s : settings) o.add(s.id, s.save());
		return o;
	}

	public void load(JsonObject o) {
		if (switchable) load(enabled, o);
		for (Setting s : settings) load(s, o);
	}

	private void load(Setting s, JsonObject o) {
		if (!o.has(s.id)) return;
		try {
			s.load(o.get(s.id));
		} catch (RuntimeException e) {
			Config.LOG.warn("Ignoring bad value for {}.{}", id, s.id);
		}
	}
}
