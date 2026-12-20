package com.example.vurgclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * VurgClient menu: black & white, tabbed (Combat / Visuals), with animated
 * open/close, tab transitions, toggle switches, sliders and color pickers.
 */
public class VurgScreen extends Screen {
	// ---- Theme ----
	private static final int BG = 0xF2101010;
	private static final int BORDER = 0x30FFFFFF;
	private static final int ROW = 0xFF151515;
	private static final int ROW_HOVER = 0xFF1C1C1C;
	private static final int TRACK = 0xFF2C2C2C;
	private static final int TEXT = 0xFFF2F2F2;
	private static final int TEXT_DIM = 0xFF8A8A8A;
	private static final int TEXT_MID = 0xFFB8B8B8;

	// ---- Layout ----
	private static final int SIDEBAR = 108;
	private static final int GAP = 4;
	private static final String[] TAB_NAMES = {"Combat", "Visuals"};

	// ---- State ----
	private final List<List<Row>> tabRows = new ArrayList<>();
	private int tab = 0;
	private float open = 0f;
	private boolean closing = false;
	private float contentFade = 1f;
	private float scrollCur = 0f;
	private float scrollTarget = 0f;
	private float indicatorY = 0f;
	private final float[] tabHover = new float[TAB_NAMES.length];
	private long lastNanos = System.nanoTime();

	private int mx, my;
	private boolean mouseDown = false;
	private Row activeRow = null;
	private int viewTop, viewBottom;
	private int maxScroll = 0;
	private int tabBtnX, tabBtnY, tabBtnW;

	public VurgScreen() {
		super(Text.literal("VurgClient"));
		buildTabs();
	}

	// =====================================================================
	// Tabs / content
	// =====================================================================

	private void buildTabs() {
		tabRows.clear();

		List<Row> combat = new ArrayList<>();
		combat.add(new Header("Kill Aura"));
		combat.add(new Toggle("Kill Aura", () -> Settings.killAura, v -> Settings.killAura = v));
		combat.add(new Slider("Range", 2.5f, 6.0f, () -> Settings.killAuraRange,
				v -> Settings.killAuraRange = v, v -> String.format("%.1f blocks", v)));
		combat.add(new Toggle("Target Players", () -> Settings.targetPlayers, v -> Settings.targetPlayers = v));
		tabRows.add(combat);

		List<Row> visuals = new ArrayList<>();
		visuals.add(new Header("World"));
		visuals.add(new Toggle("ESP", () -> Settings.esp, v -> Settings.esp = v));

		visuals.add(new Header("Display"));
		visuals.add(new Slider("Saturation", 0f, 1f, () -> Settings.saturation,
				v -> Settings.saturation = v, v -> String.format("%.0f%%", v * 100f)));
		visuals.add(new Slider("Contrast", 0f, 1f, () -> Settings.contrast,
				v -> Settings.contrast = v, v -> String.format("%.0f%%", v * 100f)));
		visuals.add(new Slider("Brightness", -1f, 1f, () -> Settings.brightness,
				v -> Settings.brightness = v, v -> String.format("%+.0f%%", v * 100f)));
		visuals.add(new Toggle("Gamma Boost", () -> Settings.gammaBoost, v -> Settings.gammaBoost = v));
		visuals.add(new Slider("Gamma", 0f, 10f, () -> Settings.gamma,
				v -> Settings.gamma = v, v -> String.format("%.2f", v)));

		visuals.add(new Header("Color Filter"));
		visuals.add(new Toggle("Enable Filter", () -> Settings.filterEnabled, v -> Settings.filterEnabled = v));
		visuals.add(new Slider("Strength", 0f, 1f, () -> Settings.filterStrength,
				v -> Settings.filterStrength = v, v -> String.format("%.0f%%", v * 100f)));
		visuals.add(new ColorPicker("Filter Color", () -> Settings.filterColor, v -> Settings.filterColor = v));

		visuals.add(new Header("Custom Colors"));
		visuals.add(new ColorPicker("ESP Outline", () -> Settings.espColor, v -> Settings.espColor = v));
		visuals.add(new ColorPicker("Menu Accent", () -> Settings.accent, v -> Settings.accent = v));

		visuals.add(new Header("Reset"));
		visuals.add(new ButtonRow("Reset Visuals", () -> {
			Settings.resetVisuals();
			buildTabs();
		}));
		tabRows.add(visuals);
	}

	private void selectTab(int i) {
		if (i == tab) return;
		tab = i;
		contentFade = 0f;
		scrollCur = 0f;
		scrollTarget = 0f;
		activeRow = null;
	}

	// =====================================================================
	// Helpers
	// =====================================================================

	private static float approach(float cur, float target, float dt, float speed) {
		return cur + (target - cur) * (1f - (float) Math.exp(-speed * dt));
	}

	private static int mul(int argb, float a) {
		int al = Math.round(((argb >>> 24) & 0xFF) * MathHelper.clamp(a, 0f, 1f));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	private static int lerpColor(int c1, int c2, float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		int a = (int) (((c1 >>> 24) & 0xFF) + ((((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
		int r = (int) (((c1 >> 16) & 0xFF) + ((((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t));
		int g = (int) (((c1 >> 8) & 0xFF) + ((((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t));
		int b = (int) ((c1 & 0xFF) + (((c2 & 0xFF) - (c1 & 0xFF)) * t));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static int hsbToRgb(float h, float s, float v) {
		h = h - (float) Math.floor(h);
		float hh = h * 6f;
		int i = (int) Math.floor(hh);
		float f = hh - i;
		float p = v * (1f - s);
		float q = v * (1f - s * f);
		float t = v * (1f - s * (1f - f));
		float r, g, b;
		switch (i % 6) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
	}

	private static void rgbToHsb(int rgb, float[] out) {
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float g = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h;
		if (d == 0f) h = 0f;
		else if (max == r) h = ((g - b) / d) % 6f;
		else if (max == g) h = (b - r) / d + 2f;
		else h = (r - g) / d + 4f;
		h /= 6f;
		if (h < 0f) h += 1f;
		out[0] = h;
		out[1] = max == 0f ? 0f : d / max;
		out[2] = max;
	}

	private static int accent() {
		return 0xFF000000 | (Settings.accent & 0xFFFFFF);
	}

	private static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		r = Math.min(r, Math.min(w, h) / 2);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int) Math.ceil(r - Math.sqrt(r * r - dy * dy));
			c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
		}
		c.fill(x, y + r, x + w, y + h - r, color);
	}

	private void text(DrawContext c, String s, int x, int y, int color) {
		// Fully transparent text would render opaque in vanilla, so skip near-invisible text.
		if ((color >>> 24) < 8) return;
		c.drawText(this.textRenderer, s, x, y, color, false);
	}

	private void boldText(DrawContext c, String s, int x, int y, int color) {
		if ((color >>> 24) < 8) return;
		c.drawText(this.textRenderer, Text.literal(s).formatted(Formatting.BOLD), x, y, color, false);
	}

	private int textWidth(String s) {
		return this.textRenderer.getWidth(s);
	}

	// =====================================================================
	// Screen
	// =====================================================================

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;
		mx = mouseX;
		my = mouseY;

		open = approach(open, closing ? 0f : 1f, dt, 16f);
		if (closing && open < 0.03f) {
			this.close();
			return;
		}
		float ease = open * open * (3f - 2f * open);

		// Dim background (no vanilla blur).
		c.fill(0, 0, this.width, this.height, mul(0x99000000, ease));

		int pw = Math.min(420, this.width - 20);
		int ph = Math.min(280, this.height - 20);
		int px = (this.width - pw) / 2;
		int py = (this.height - ph) / 2 + Math.round((1f - ease) * 14f);

		// Panel
		roundRect(c, px - 1, py - 1, pw + 2, ph + 2, 7, mul(BORDER, ease));
		roundRect(c, px, py, pw, ph, 6, mul(BG, ease));

		// Brand
		boldText(c, "VURGCLIENT", px + 16, py + 16, mul(TEXT, ease));
		text(c, "1.21.11", px + 16, py + 28, mul(TEXT_DIM, ease));

		// Sidebar divider
		c.fill(px + SIDEBAR, py + 14, px + SIDEBAR + 1, py + ph - 14, mul(0x1FFFFFFF, ease));

		// Tab buttons
		tabBtnX = px + 10;
		tabBtnY = py + 54;
		tabBtnW = SIDEBAR - 20;
		float targetIndicator = tab * 28f;
		indicatorY = approach(indicatorY, targetIndicator, dt, 16f);
		roundRect(c, tabBtnX, tabBtnY + Math.round(indicatorY), tabBtnW, 22, 4, mul(0x20FFFFFF, ease));
		roundRect(c, tabBtnX, tabBtnY + Math.round(indicatorY) + 5, 2, 12, 1, mul(accent(), ease));
		for (int i = 0; i < TAB_NAMES.length; i++) {
			int by = tabBtnY + i * 28;
			boolean over = mx >= tabBtnX && mx < tabBtnX + tabBtnW && my >= by && my < by + 22;
			tabHover[i] = approach(tabHover[i], over ? 1f : 0f, dt, 16f);
			int base = i == tab ? TEXT : lerpColor(TEXT_DIM, TEXT_MID, tabHover[i]);
			text(c, TAB_NAMES[i], tabBtnX + 12, by + 7, mul(base, ease));
		}

		text(c, "RShift: close", px + 16, py + ph - 22, mul(0xFF5C5C5C, ease));

		// Content header
		int cx = px + SIDEBAR + 16;
		int cw = pw - SIDEBAR - 32;
		contentFade = approach(contentFade, 1f, dt, 12f);
		float contentAlpha = ease * contentFade;
		int offX = Math.round((1f - contentFade) * 14f);

		boldText(c, TAB_NAMES[tab], cx + offX, py + 16, mul(TEXT, contentAlpha));
		c.fill(cx, py + 32, cx + cw, py + 33, mul(0x1FFFFFFF, ease));

		viewTop = py + 42;
		viewBottom = py + ph - 12;
		int viewH = viewBottom - viewTop;

		// Scrolling
		List<Row> rows = tabRows.get(tab);
		int total = -GAP + 8;
		for (Row r : rows) total += r.height + GAP;
		maxScroll = Math.max(0, total - viewH);
		scrollTarget = MathHelper.clamp(scrollTarget, 0f, maxScroll);
		scrollCur = approach(scrollCur, scrollTarget, dt, 18f);

		// Drag handling for the row being held
		if (activeRow != null && mouseDown) {
			activeRow.drag(mx, my);
		}

		// Rows
		c.enableScissor(cx - 6, viewTop, cx + cw + 10, viewBottom);
		int y = viewTop - Math.round(scrollCur);
		for (Row r : rows) {
			r.draw(c, cx + offX, y, cw, contentAlpha, dt);
			y += r.height + GAP;
		}
		c.disableScissor();

		// Scrollbar
		if (maxScroll > 0) {
			int trackH = viewH;
			int thumbH = Math.max(18, trackH * viewH / total);
			int thumbY = viewTop + Math.round((trackH - thumbH) * (scrollCur / maxScroll));
			roundRect(c, cx + cw + 6, thumbY, 2, thumbH, 1, mul(0x55FFFFFF, contentAlpha));
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		// Drawn manually in render() so there is no vanilla blur behind the menu.
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return true;
		mouseDown = true;

		for (int i = 0; i < TAB_NAMES.length; i++) {
			int by = tabBtnY + i * 28;
			if (mx >= tabBtnX && mx < tabBtnX + tabBtnW && my >= by && my < by + 22) {
				selectTab(i);
				return true;
			}
		}

		if (my >= viewTop && my < viewBottom) {
			for (Row r : tabRows.get(tab)) {
				if (r.contains(mx, my)) {
					activeRow = r;
					r.press(mx, my);
					break;
				}
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		mouseDown = false;
		if (activeRow != null) {
			activeRow.release();
			activeRow = null;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		scrollTarget = MathHelper.clamp(scrollTarget - (float) vertical * 28f, 0f, maxScroll);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.getKeycode();
		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || key == GLFW.GLFW_KEY_ESCAPE) {
			closing = true;
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false; // handled in keyPressed so ESC also plays the close animation
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		Settings.save();
	}

	// =====================================================================
	// Rows
	// =====================================================================

	private abstract class Row {
		final int height;
		int lx, ly, lw;
		float hover = 0f;

		Row(int height) {
			this.height = height;
		}

		abstract void draw(DrawContext c, int x, int y, int w, float a, float dt);

		void press(int mx, int my) {}

		void drag(int mx, int my) {}

		void release() {}

		boolean contains(int mx, int my) {
			return mx >= lx && mx < lx + lw && my >= ly && my < ly + height;
		}

		void place(int x, int y, int w) {
			lx = x;
			ly = y;
			lw = w;
		}

		boolean hovered() {
			return (contains(mx, my) && my >= viewTop && my < viewBottom) || (activeRow == this && mouseDown);
		}

		void background(DrawContext c, int x, int y, int w, float a) {
			roundRect(c, x, y, w, height, 4, mul(lerpColor(ROW, ROW_HOVER, hover), a));
		}
	}

	private class Header extends Row {
		final String label;

		Header(String label) {
			super(22);
			this.label = label.toUpperCase();
		}

		@Override
		void draw(DrawContext c, int x, int y, int w, float a, float dt) {
			place(x, y, w);
			text(c, label, x + 2, y + 11, mul(TEXT_DIM, a));
			int lineX = x + 2 + textWidth(label) + 8;
			c.fill(lineX, y + 15, x + w, y + 16, mul(0x1FFFFFFF, a));
		}

		@Override
		boolean contains(int mx, int my) {
			return false;
		}
	}

	private class Toggle extends Row {
		final String label;
		final BooleanSupplier get;
		final Consumer<Boolean> set;
		float t;

		Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
			super(28);
			this.label = label;
			this.get = get;
			this.set = set;
			this.t = get.getAsBoolean() ? 1f : 0f;
		}

		@Override
		void draw(DrawContext c, int x, int y, int w, float a, float dt) {
			place(x, y, w);
			hover = approach(hover, hovered() ? 1f : 0f, dt, 16f);
			t = approach(t, get.getAsBoolean() ? 1f : 0f, dt, 14f);
			background(c, x, y, w, a);

			text(c, label, x + 10, y + 10, mul(lerpColor(TEXT_MID, TEXT, Math.max(hover, t)), a));

			int sx = x + w - 38;
			int sy = y + 8;
			roundRect(c, sx, sy, 26, 12, 6, mul(lerpColor(TRACK, accent(), t), a));
			int kx = sx + 2 + Math.round(t * 14f);
			roundRect(c, kx, sy + 2, 8, 8, 4, mul(lerpColor(0xFF8E8E8E, 0xFF0A0A0A, t), a));
		}

		@Override
		void press(int mx, int my) {
			set.accept(!get.getAsBoolean());
		}
	}

	private class Slider extends Row {
		final String label;
		final float min, max;
		final Supplier<Float> get;
		final Consumer<Float> set;
		final Function<Float, String> fmt;
		float shown;

		Slider(String label, float min, float max, Supplier<Float> get, Consumer<Float> set, Function<Float, String> fmt) {
			super(36);
			this.label = label;
			this.min = min;
			this.max = max;
			this.get = get;
			this.set = set;
			this.fmt = fmt;
			this.shown = (get.get() - min) / (max - min);
		}

		@Override
		void draw(DrawContext c, int x, int y, int w, float a, float dt) {
			place(x, y, w);
			boolean dragging = activeRow == this && mouseDown;
			hover = approach(hover, hovered() ? 1f : 0f, dt, 16f);
			float ratio = MathHelper.clamp((get.get() - min) / (max - min), 0f, 1f);
			shown = approach(shown, ratio, dt, dragging ? 40f : 16f);
			background(c, x, y, w, a);

			text(c, label, x + 10, y + 7, mul(lerpColor(TEXT_MID, TEXT, hover), a));
			String v = fmt.apply(get.get());
			text(c, v, x + w - 10 - textWidth(v), y + 7, mul(lerpColor(TEXT_DIM, TEXT_MID, hover), a));

			int tx = x + 10;
			int tw = w - 20;
			int ty = y + 25;
			roundRect(c, tx, ty, tw, 3, 1, mul(TRACK, a));
			int fw = Math.max(2, Math.round(tw * shown));
			roundRect(c, tx, ty, fw, 3, 1, mul(accent(), a));
			int ks = 7 + Math.round(2f * hover);
			roundRect(c, tx + fw - ks / 2, ty + 1 - ks / 2, ks, ks, ks / 2, mul(0xFFFFFFFF, a));
		}

		private void apply(int mx) {
			float r = MathHelper.clamp((mx - (lx + 10)) / (float) (lw - 20), 0f, 1f);
			set.accept(min + r * (max - min));
		}

		@Override
		void press(int mx, int my) {
			apply(mx);
		}

		@Override
		void drag(int mx, int my) {
			apply(mx);
		}
	}

	private class ColorPicker extends Row {
		final String label;
		final Supplier<Integer> get;
		final Consumer<Integer> set;
		final float[] hsb = new float[3];
		int strip = -1;

		ColorPicker(String label, Supplier<Integer> get, Consumer<Integer> set) {
			super(98);
			this.label = label;
			this.get = get;
			this.set = set;
			int rgb = get.get();
			rgbToHsb(rgb, hsb);
		}

		private int stripColor(int i, float t) {
			return switch (i) {
				case 0 -> hsbToRgb(t, 1f, 1f);
				case 1 -> hsbToRgb(hsb[0], t, 1f);
				default -> hsbToRgb(hsb[0], hsb[1], t);
			};
		}

		@Override
		void draw(DrawContext c, int x, int y, int w, float a, float dt) {
			place(x, y, w);
			hover = approach(hover, hovered() ? 1f : 0f, dt, 16f);
			background(c, x, y, w, a);

			int rgb = hsbToRgb(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
			text(c, label, x + 10, y + 10, mul(lerpColor(TEXT_MID, TEXT, hover), a));
			text(c, String.format("#%06X", rgb), x + 10 + textWidth(label) + 8, y + 10, mul(TEXT_DIM, a));

			roundRect(c, x + w - 48, y + 6, 38, 16, 4, mul(0x40FFFFFF, a));
			roundRect(c, x + w - 47, y + 7, 36, 14, 3, mul(0xFF000000 | rgb, a));

			int sx = x + 10;
			int sw = w - 20;
			for (int i = 0; i < 3; i++) {
				int sy = y + 34 + i * 22;
				roundRect(c, sx - 1, sy - 1, sw + 2, 12, 3, mul(0x30FFFFFF, a));
				for (int p = 0; p < sw; p += 2) {
					float t = p / (float) (sw - 1);
					c.fill(sx + p, sy, sx + Math.min(p + 2, sw), sy + 10, mul(0xFF000000 | (stripColor(i, t) & 0xFFFFFF), a));
				}
				int mk = sx + Math.round(hsb[i] * (sw - 1));
				c.fill(mk - 2, sy - 2, mk + 3, sy + 12, mul(0xFF0A0A0A, a));
				c.fill(mk - 1, sy - 1, mk + 2, sy + 11, mul(0xFFFFFFFF, a));
			}
		}

		private void apply(int mx) {
			if (strip < 0) return;
			hsb[strip] = MathHelper.clamp((mx - (lx + 10)) / (float) (lw - 20), 0f, 1f);
			set.accept(hsbToRgb(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF);
		}

		@Override
		void press(int mx, int my) {
			strip = -1;
			for (int i = 0; i < 3; i++) {
				int sy = ly + 34 + i * 22;
				if (my >= sy - 5 && my < sy + 16) {
					strip = i;
					break;
				}
			}
			apply(mx);
		}

		@Override
		void drag(int mx, int my) {
			apply(mx);
		}

		@Override
		void release() {
			strip = -1;
		}
	}

	private class ButtonRow extends Row {
		final String label;
		final Runnable action;

		ButtonRow(String label, Runnable action) {
			super(28);
			this.label = label;
			this.action = action;
		}

		@Override
		void draw(DrawContext c, int x, int y, int w, float a, float dt) {
			place(x, y, w);
			hover = approach(hover, hovered() ? 1f : 0f, dt, 16f);
			background(c, x, y, w, a);
			roundRect(c, x, y, w, height, 4, mul(lerpColor(0x00FFFFFF, 0x14FFFFFF, hover), a));
			text(c, label, x + (w - textWidth(label)) / 2, y + 10, mul(lerpColor(TEXT_MID, TEXT, hover), a));
		}

		@Override
		void press(int mx, int my) {
			action.run();
		}
	}
}
