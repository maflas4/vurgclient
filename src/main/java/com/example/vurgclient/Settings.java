package com.example.vurgclient;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** All module/visual settings. Visual settings persist to config/vurgclient.properties. */
public final class Settings {
	// Combat (not persisted: always starts off)
	public static boolean killAura = false;
	public static boolean targetPlayers = true;
	public static float killAuraRange = 4.0f;

	// World
	public static boolean esp = false;

	// Display (1.0 = vanilla for saturation/contrast, 0.0 = vanilla for brightness)
	public static float saturation = 1.0f;
	public static float contrast = 1.0f;
	public static float brightness = 0.0f;
	public static boolean gammaBoost = false;
	public static float gamma = 1.0f;

	// Color filter
	public static boolean filterEnabled = false;
	public static float filterStrength = 0.35f;
	public static int filterColor = 0xFF9A3C;

	// Custom colors (RGB, no alpha)
	public static int espColor = 0xFFFFFF;
	public static int accent = 0xFFFFFF;

	private Settings() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("vurgclient.properties");
	}

	public static void resetVisuals() {
		saturation = 1.0f;
		contrast = 1.0f;
		brightness = 0.0f;
		gammaBoost = false;
		gamma = 1.0f;
		filterEnabled = false;
		filterStrength = 0.35f;
		filterColor = 0xFF9A3C;
		espColor = 0xFFFFFF;
		accent = 0xFFFFFF;
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("killAuraRange", String.valueOf(killAuraRange));
		p.setProperty("targetPlayers", String.valueOf(targetPlayers));
		p.setProperty("saturation", String.valueOf(saturation));
		p.setProperty("contrast", String.valueOf(contrast));
		p.setProperty("brightness", String.valueOf(brightness));
		p.setProperty("gammaBoost", String.valueOf(gammaBoost));
		p.setProperty("gamma", String.valueOf(gamma));
		p.setProperty("filterEnabled", String.valueOf(filterEnabled));
		p.setProperty("filterStrength", String.valueOf(filterStrength));
		p.setProperty("filterColor", String.valueOf(filterColor));
		p.setProperty("espColor", String.valueOf(espColor));
		p.setProperty("accent", String.valueOf(accent));
		try {
			Files.createDirectories(file().getParent());
		} catch (IOException ignored) {
		}
		try (OutputStream out = Files.newOutputStream(file())) {
			p.store(out, "VurgClient settings");
		} catch (IOException ignored) {
		}
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		Properties p = new Properties();
		try (InputStream in = Files.newInputStream(f)) {
			p.load(in);
		} catch (IOException e) {
			return;
		}
		killAuraRange = f(p, "killAuraRange", killAuraRange, 2.5f, 6.0f);
		targetPlayers = b(p, "targetPlayers", targetPlayers);
		saturation = f(p, "saturation", saturation, 0f, 1f);
		contrast = f(p, "contrast", contrast, 0f, 1f);
		brightness = f(p, "brightness", brightness, -1f, 1f);
		gammaBoost = b(p, "gammaBoost", gammaBoost);
		gamma = f(p, "gamma", gamma, 0f, 10f);
		filterEnabled = b(p, "filterEnabled", filterEnabled);
		filterStrength = f(p, "filterStrength", filterStrength, 0f, 1f);
		filterColor = i(p, "filterColor", filterColor);
		espColor = i(p, "espColor", espColor);
		accent = i(p, "accent", accent);
	}

	private static float f(Properties p, String k, float d, float min, float max) {
		try {
			float v = Float.parseFloat(p.getProperty(k, String.valueOf(d)));
			return Math.max(min, Math.min(max, v));
		} catch (NumberFormatException e) {
			return d;
		}
	}

	private static boolean b(Properties p, String k, boolean d) {
		return Boolean.parseBoolean(p.getProperty(k, String.valueOf(d)));
	}

	private static int i(Properties p, String k, int d) {
		try {
			return Integer.parseInt(p.getProperty(k, String.valueOf(d))) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return d;
		}
	}
}
