package dev.donuthud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.TreeMap;

import net.fabricmc.loader.api.FabricLoader;

/** Everything the player can edit. Saved to config/donuthud.json. */
public class HudConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donuthud.json");

	public static HudConfig INSTANCE = new HudConfig();

	// ---- Worth tooltips ----
	public boolean worthEnabled = true;
	/** If true, the tooltip shows price x stack size (e.g. 64 cobblestone). */
	public boolean worthMultiplyByCount = false;
	/** Price used for items with no price of their own. Negative = show nothing. */
	public double defaultPrice = -1;
	/** item id (e.g. "minecraft:dark_oak_sign") -> price of ONE item. */
	public TreeMap<String, Double> prices = new TreeMap<>();

	// ---- Scoreboard ----
	public boolean boardEnabled = true;
	/** Hide the server's own sidebar while ours is showing. */
	public boolean hideServerBoard = true;
	/** Empty = your own username. */
	public String title = "";
	public boolean smallCapsTitle = true;
	public String money = "2.7B";
	public String shards = "1.1K";
	public String kills = "241";
	public String playtime = "11d 14h";

	public HudConfig() {
		prices.put("minecraft:dark_oak_sign", 1700.0);
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				HudConfig loaded = GSON.fromJson(r, HudConfig.class);
				if (loaded != null) {
					if (loaded.prices == null) loaded.prices = new TreeMap<>();
					INSTANCE = loaded;
				}
			} catch (Exception e) {
				DonutHud.LOGGER.error("Could not read {}, using defaults", FILE, e);
			}
		}
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(INSTANCE, w);
			}
		} catch (Exception e) {
			DonutHud.LOGGER.error("Could not save {}", FILE, e);
		}
	}

	// ---- Number helpers ----

	/** Parses "1.7K", "2.7b", "1,500", "3M" etc. Returns NaN if it isn't a number. */
	public static double parseAmount(String raw) {
		String s = raw.trim().replace(",", "").replace("$", "").toUpperCase(Locale.ROOT);
		if (s.isEmpty()) return Double.NaN;
		double mult = 1;
		char last = s.charAt(s.length() - 1);
		switch (last) {
			case 'K' -> mult = 1e3;
			case 'M' -> mult = 1e6;
			case 'B' -> mult = 1e9;
			case 'T' -> mult = 1e12;
			case 'Q' -> mult = 1e15;
			default -> { }
		}
		if (mult != 1) s = s.substring(0, s.length() - 1);
		try {
			return Double.parseDouble(s) * mult;
		} catch (NumberFormatException e) {
			return Double.NaN;
		}
	}

	/** Formats like DonutSMP: 241, 1.7K, 2.7B. */
	public static String formatAmount(double v) {
		String[] suffix = {"", "K", "M", "B", "T", "Q"};
		int i = 0;
		double abs = Math.abs(v);
		while (abs >= 1000 && i < suffix.length - 1) {
			abs /= 1000;
			v /= 1000;
			i++;
		}
		String num = (i == 0)
				? trim(String.format(Locale.ROOT, "%.2f", v))
				: trim(String.format(Locale.ROOT, "%.1f", Math.floor(v * 10 + 1e-6) / 10));
		return num + suffix[i];
	}

	/** Scoreboard values: numbers get the K/M/B treatment, anything else is shown as typed. */
	public static String displayValue(String raw) {
		double d = parseAmount(raw);
		return Double.isNaN(d) ? raw : formatAmount(d);
	}

	private static String trim(String s) {
		if (s.contains(".")) {
			s = s.replaceAll("0+$", "");
			if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
		}
		return s;
	}
}
