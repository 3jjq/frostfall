package dev.neko.frostfall.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loads and saves config/frostfall.json. */
public final class Config {
	public static final Logger LOG = LoggerFactory.getLogger("Frostfall");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("frostfall.json");

	private Config() {
	}

	public static JsonObject toJson() {
		JsonObject root = new JsonObject();
		for (Feature f : Features.ALL) root.add(f.id, f.save());
		return root;
	}

	public static void fromJson(JsonObject root) {
		for (Feature f : Features.ALL) if (root.has(f.id) && root.get(f.id).isJsonObject()) f.load(root.getAsJsonObject(f.id));
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			fromJson(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject());
		} catch (IOException | RuntimeException e) {
			// keep the broken file so that nobody loses a config to one typo
			LOG.error("Could not read {}, using defaults (old file kept as frostfall.json.broken)", FILE, e);
			try {
				Files.move(FILE, FILE.resolveSibling("frostfall.json.broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
				LOG.warn("Could not back up the broken config");
			}
		}
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Path tmp = FILE.resolveSibling("frostfall.json.tmp");
			Files.writeString(tmp, GSON.toJson(toJson()));
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOG.error("Could not save the config", e);
		}
	}
}
