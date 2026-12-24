package it.rameelettrico.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.RandomSource;

/**
 * Effetto a schermo stile tridente elettrico: bordo azzurro che sfarfalla, saette che entrano dai lati,
 * lampo bianco finale. Solo quando ti colpisce un altro giocatore.
 */
public final class ShockOverlay {
	private static int left;
	private static int total = 1;
	private static final RandomSource R = RandomSource.create();

	private ShockOverlay() {}

	public static void trigger(int ticks) {
		left = Math.max(left, ticks);
		total = Math.max(1, left);
	}

	private static float flash;

	/** Lampo bianco su tutto lo schermo quando cade un fulmine grosso vicino. */
	public static void flash(float strength) {
		flash = Math.max(flash, Math.min(1F, strength));
	}

	public static void tick() {
		if (left > 0) left--;
		flash *= 0.6F;
		if (flash < 0.02F) flash = 0;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (flash > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int) (110 * flash) << 24) | 0xDFFBFF);
		if (left <= 0) return;
		int w = g.guiWidth(), h = g.guiHeight();
		float a = left / (float) total;
		float fl = R.nextFloat() < 0.35F ? 1F : 0.55F;

		// bordo che sfuma verso l'interno
		int bands = 14;
		for (int i = 0; i < bands; i++) {
			float k = 1F - i / (float) bands;
			int alpha = (int) (150 * a * fl * k * k);
			int col = (alpha << 24) | (i < 3 ? 0xD2FFFF : 0x3CD2FF);
			int s = i * Math.max(2, Math.min(w, h) / 60);
			int t = Math.max(2, Math.min(w, h) / 60);
			g.fill(s, s, w - s, s + t, col);
			g.fill(s, h - s - t, w - s, h - s, col);
			g.fill(s, s + t, s + t, h - s - t, col);
			g.fill(w - s - t, s + t, w - s, h - s - t, col);
		}

		// saette dai quattro lati
		for (int i = 0; i < 5; i++) {
			int side = i % 4;
			int x, y, dx, dy;
			switch (side) {
				case 0 -> { x = R.nextInt(w); y = 0; dx = 0; dy = 1; }
				case 1 -> { x = w - 1; y = R.nextInt(h); dx = -1; dy = 0; }
				case 2 -> { x = R.nextInt(w); y = h - 1; dx = 0; dy = -1; }
				default -> { x = 0; y = R.nextInt(h); dx = 1; dy = 0; }
			}
			int len = (int) (Math.min(w, h) * (0.15 + R.nextFloat() * 0.18));
			int alphaGlow = (int) (110 * a), alphaCore = (int) (255 * a);
			for (int s = 0; s < len; s += 3) {
				x += dx * 3 + (dx == 0 ? R.nextInt(7) - 3 : 0);
				y += dy * 3 + (dy == 0 ? R.nextInt(7) - 3 : 0);
				g.fill(x - 2, y - 2, x + 3, y + 3, (alphaGlow << 24) | 0x5FF2FF);
				g.fill(x, y, x + 2, y + 2, (alphaCore << 24) | 0xFFFFFF);
			}
		}

		// lampo iniziale
		if (left > total - 3) g.fill(0, 0, w, h, ((int) (140 * a) << 24) | 0xE6FFFF);
	}
}
