package dev.neko.frostfall.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.neko.frostfall.config.Setting.Pick;
import java.time.LocalDate;
import java.time.Month;
import java.util.BitSet;

/** 24 doors, each one unlocks an option somewhere in the mod. */
public final class Advent extends Feature {
	public static final int DOORS = 24;

	/** What waits behind a door. */
	public record Reward(Feature feature, Pick pick, int option) {
		public String name() {
			return pick.options[option];
		}
	}

	private final BitSet opened = new BitSet();
	public boolean unlockAll;
	private Reward[] rewards;

	Advent() {
		super(null, "advent", "Advent Calendar", "gift", "24 doors, 24 surprises", true, false);
	}

	/** Doors follow the real calendar in December and all stay available until 6 January. */
	public static int lastDoor(LocalDate today) {
		if (today.getMonth() == Month.DECEMBER) return Math.min(today.getDayOfMonth(), DOORS);
		return today.getMonth() == Month.JANUARY && today.getDayOfMonth() <= 6 ? DOORS : 0;
	}

	public boolean canOpen(int door) {
		return unlockAll || door <= lastDoor(LocalDate.now());
	}

	public boolean isOpen(int door) {
		return unlockAll || opened.get(door);
	}

	/** True when the door itself was opened, no matter the "unlock all" option. */
	public boolean wasOpened(int door) {
		return opened.get(door);
	}

	public void open(int door) {
		if (canOpen(door)) opened.set(door);
	}

	public int count() {
		return opened.cardinality();
	}

	public Reward reward(int door) {
		if (rewards == null) {
			rewards = new Reward[DOORS + 1];
			for (Feature f : Features.ALL)
				for (Setting s : f.settings)
					if (s instanceof Pick p) for (int i = 0; i < p.doors.length; i++) if (p.doors[i] > 0) rewards[p.doors[i]] = new Reward(f, p, i);
		}
		return rewards[door];
	}

	@Override
	public void reset() {
		// opened doors are progress, not a setting
	}

	@Override
	public JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("unlock_all", unlockAll);
		JsonArray a = new JsonArray();
		opened.stream().forEach(a::add);
		o.add("opened", a);
		return o;
	}

	@Override
	public void load(JsonObject o) {
		if (o.has("unlock_all")) unlockAll = o.get("unlock_all").getAsBoolean();
		if (o.has("opened")) for (JsonElement e : o.getAsJsonArray("opened")) if (e.getAsInt() >= 1 && e.getAsInt() <= DOORS) opened.set(e.getAsInt());
	}
}
