package dev.neko.frostfall.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.function.BooleanSupplier;

/** One adjustable value of a {@link Feature}. */
public abstract sealed class Setting {
	public final String id, name, hint;
	public BooleanSupplier visible = () -> true;

	Setting(String id, String name, String hint) {
		this.id = id;
		this.name = name;
		this.hint = hint;
	}

	public abstract JsonElement save();

	/** Accepts anything a user could have typed into the file; wrong values are ignored by the caller. */
	public abstract void load(JsonElement json);

	public abstract void reset();

	public abstract boolean isDefault();

	public static final class Toggle extends Setting {
		public boolean on;
		private final boolean def;

		public Toggle(String id, String name, String hint, boolean def) {
			super(id, name, hint);
			this.on = this.def = def;
		}

		@Override public JsonElement save() { return new JsonPrimitive(on); }
		@Override public void load(JsonElement json) { on = json.getAsBoolean(); }
		@Override public void reset() { on = def; }
		@Override public boolean isDefault() { return on == def; }
	}

	public static final class Slider extends Setting {
		public final double min, max, step;
		public final String unit;
		private double value;
		private final double def;

		public Slider(String id, String name, String hint, double def, double min, double max, double step, String unit) {
			super(id, name, hint);
			this.min = min;
			this.max = max;
			this.step = step;
			this.unit = unit;
			this.value = this.def = def;
		}

		public float get() {
			return (float) value;
		}

		public int getInt() {
			return (int) Math.round(value);
		}

		public void set(double v) {
			if (Double.isFinite(v)) value = Math.clamp(min + Math.round((v - min) / step) * step, min, max);
		}

		public float fraction() {
			return (float) ((value - min) / (max - min));
		}

		public String label() {
			return (step >= 1 ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", value)) + unit;
		}

		@Override public JsonElement save() { return new JsonPrimitive(Math.round(value * 1000) / 1000.0); }
		@Override public void load(JsonElement json) { set(json.getAsDouble()); }
		@Override public void reset() { value = def; }
		@Override public boolean isDefault() { return Math.abs(value - def) < 1e-6; }
	}

	/** A choice between named options. Options can be locked behind an advent door. */
	public static final class Pick extends Setting {
		public final String[] options;
		/** Advent door per option, 0 = always available. */
		public final int[] doors;
		private int index;

		public Pick(String id, String name, String hint, String[] options, int[] doors) {
			super(id, name, hint);
			this.options = options;
			this.doors = doors;
		}

		/** The chosen option, or the free first one while the choice is still locked. */
		public int get() {
			return unlocked(index) ? index : 0;
		}

		public void set(int i) {
			index = Math.clamp(i, 0, options.length - 1);
		}

		public boolean unlocked(int i) {
			return doors[i] == 0 || Features.ADVENT.isOpen(doors[i]);
		}

		@Override public JsonElement save() { return new JsonPrimitive(options[index]); }
		@Override public void load(JsonElement json) {
			for (int i = 0; i < options.length; i++) if (options[i].equalsIgnoreCase(json.getAsString())) index = i;
		}
		@Override public void reset() { index = 0; }
		@Override public boolean isDefault() { return index == 0; }
	}

	public static final class Tint extends Setting {
		public int argb;
		public final boolean alpha;
		private final int def;

		public Tint(String id, String name, String hint, int def, boolean alpha) {
			super(id, name, hint);
			this.argb = this.def = def;
			this.alpha = alpha;
		}

		@Override public JsonElement save() { return new JsonPrimitive(String.format("#%08X", argb)); }
		@Override public void load(JsonElement json) {
			argb = (int) Long.parseLong(json.getAsString().replace("#", ""), 16);
			if (!alpha) argb |= 0xFF000000;
		}
		@Override public void reset() { argb = def; }
		@Override public boolean isDefault() { return argb == def; }
	}
}
