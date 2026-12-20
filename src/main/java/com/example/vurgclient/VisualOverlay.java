package com.example.vurgclient;

import net.minecraft.client.gui.DrawContext;

/**
 * Screen-wide color adjustments drawn over the world (under the HUD).
 * Saturation/contrast "fade" the image toward gray, brightness lightens or darkens,
 * and the color filter tints it.
 */
public final class VisualOverlay {
	private VisualOverlay() {}

	private static int argb(int rgb, float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	public static void draw(DrawContext ctx) {
		int w = ctx.getScaledWindowWidth();
		int h = ctx.getScaledWindowHeight();

		// Faded look: blend toward mid-gray. Lower saturation/contrast = stronger fade.
		float a1 = (1f - Settings.saturation) * 0.6f;
		float a2 = (1f - Settings.contrast) * 0.6f;
		float fade = 1f - (1f - a1) * (1f - a2);
		if (fade > 0.004f) {
			ctx.fill(0, 0, w, h, argb(0x7F7F7F, fade));
		}

		// Brightness: positive lightens, negative darkens.
		float b = Settings.brightness;
		if (b > 0.004f) {
			ctx.fill(0, 0, w, h, argb(0xFFFFFF, b * 0.45f));
		} else if (b < -0.004f) {
			ctx.fill(0, 0, w, h, argb(0x000000, -b * 0.8f));
		}

		// Color filter tint.
		if (Settings.filterEnabled && Settings.filterStrength > 0.004f) {
			ctx.fill(0, 0, w, h, argb(Settings.filterColor, Settings.filterStrength * 0.5f));
		}
	}
}
