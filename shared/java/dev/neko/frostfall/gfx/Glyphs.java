package dev.neko.frostfall.gfx;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Metrics of the distance field atlas (made by tools/textures.py). */
public final class Glyphs {
	public enum Face { BODY, BOLD, DISPLAY }

	/** cell = x, y, w, h in the atlas, then offset x, offset y (from the baseline) and advance. */
	record Font(float cap, float space, Map<Integer, float[]> glyphs) {
	}

	static final float EM;
	static final Map<Face, Font> FONTS = new HashMap<>();
	private static final Map<String, float[]> ICONS = new HashMap<>();

	static {
		try (var in = new InputStreamReader(Glyphs.class.getResourceAsStream("/assets/frostfall/glyphs.json"), StandardCharsets.UTF_8)) {
			JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
			EM = json.get("em").getAsFloat();
			for (Face face : Face.values()) {
				JsonObject o = json.getAsJsonObject("fonts").getAsJsonObject(face.name().toLowerCase());
				Map<Integer, float[]> glyphs = new HashMap<>();
				o.getAsJsonObject("glyphs").asMap().forEach((k, v) -> glyphs.put(Integer.parseInt(k), cell(v.getAsJsonArray())));
				FONTS.put(face, new Font(o.get("cap").getAsFloat(), o.get("space").getAsFloat(), glyphs));
			}
			json.getAsJsonObject("icons").asMap().forEach((k, v) -> ICONS.put(k, cell(v.getAsJsonArray())));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private Glyphs() {
	}

	private static float[] cell(JsonArray a) {
		float[] out = new float[a.size()];
		for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
		return out;
	}

	static float[] icon(String name) {
		float[] cell = ICONS.get(name);
		if (cell == null) throw new IllegalArgumentException("Unknown icon " + name);
		return cell;
	}

	static float[] glyph(Font font, int c) {
		float[] g = font.glyphs.get(c);
		return g != null ? g : font.glyphs.get((int) '?');
	}

	public static float width(Face face, String s, float size) {
		Font font = FONTS.get(face);
		float w = 0;
		for (int i = 0; i < s.length(); i++) w += s.charAt(i) == ' ' ? font.space : glyph(font, s.charAt(i))[6];
		return w * size / EM;
	}
}
