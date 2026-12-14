package it.rameelettrico.client;

import it.rameelettrico.net.CinePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/**
 * Scena del colpo dall'alto col martello, lato client, a tempo normale.
 * Stacco netto su una vista di lato: si vedono insieme il giocatore e il mob. Il giocatore salta in alto col martello
 * sopra la testa, piomba sul mob e resta giù in posa mentre cadono i 4 fulmini. Poi stacco netto di ritorno alla visuale normale.
 * Niente passaggio graduale dalla testa: la telecamera non attraversa mai il corpo del giocatore.
 */
public final class CinematicCamera {
	private static boolean active;
	private static long startMs;
	private static int durMs;
	private static Vec3 target = Vec3.ZERO;
	private static Vec3 start = Vec3.ZERO;
	private static float baseYaw;

	/** Fasi (frazioni della durata): salita col martello alzato, picchiata, schianto, posa ferma, fine. */
	private static final float RISE_END = 0.14F, SLAM_END = 0.22F, OUT_START = 0.9F;
	/** Altezza del salto e quanto parte indietro rispetto al mob, in blocchi. */
	private static final double JUMP = 2.4, LUNGE = 1.3;

	private CinematicCamera() {}

	public static void start(CinePayload p) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		active = true;
		startMs = Util.getMillis();
		durMs = p.millis();
		target = new Vec3(p.x(), p.y(), p.z());
		start = mc.player.position();
		baseYaw = mc.player.getYRot();
	}

	public static boolean active() {
		if (active && progress() >= 1) active = false;
		return active;
	}

	public static void stop() {
		active = false;
	}

	public static float progress() {
		return Math.min(1F, (Util.getMillis() - startMs) / (float) Math.max(1, durMs));
	}

	private static double clamp(double t) {
		return Math.max(0, Math.min(1, t));
	}

	private static double ease(double t) {
		t = clamp(t);
		return t * t * (3 - 2 * t);
	}

	/** Spostamento del corpo disegnato: sale indietro e in alto, poi piomba sul mob. Lo usa il mixin del renderer. */
	public static Vec3 bodyOffset() {
		double t = progress();
		double y, back;
		if (t < RISE_END) {
			double u = clamp(t / RISE_END);
			y = JUMP * (1 - (1 - u) * (1 - u));   // sale e rallenta in cima
			back = LUNGE;
		} else if (t < SLAM_END) {
			double u = clamp((t - RISE_END) / (SLAM_END - RISE_END));
			y = JUMP * (1 - u * u);               // giù sempre più veloce
			back = LUNGE * (1 - u);
		} else {
			y = 0;
			back = 0;
		}
		// all'inizio del salto parte da terra, dove si trova già il giocatore
		double lift = clamp(t / 0.03);
		double yaw = Math.toRadians(baseYaw);
		return new Vec3(Math.sin(yaw) * back * lift, y * lift, -Math.cos(yaw) * back * lift);
	}

	/** Punto guardato: a metà fra il giocatore e il mob, all'altezza giusta per vedere anche il salto. */
	private static Vec3 focus() {
		Vec3 m = start.lerp(target, 0.5);
		return new Vec3(m.x, Math.min(start.y, target.y) + 1.6, m.z);
	}

	/** Di lato, perpendicolare alla linea giocatore-mob, e gira piano di 25°. */
	private static Vec3 camPos() {
		double t = progress();
		double a = Math.toRadians(baseYaw + 78 + 25 * ease(t / OUT_START));
		double r = 6.2 - 0.6 * ease(t);
		return focus().add(Math.sin(a) * r, 0.6, -Math.cos(a) * r);
	}

	public static Vec3 cameraPos() {
		return camPos();
	}

	public static float[] cameraRot() {
		Vec3 d = focus().subtract(camPos());
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		return new float[] {yaw, pitch};
	}

	/** Per tutta la scena la visuale è da fuori. */
	public static boolean detached() {
		return active();
	}

	/** Posa: martello alzato a due mani durante il salto, schianto, poi fermo giù mentre cadono i fulmini. */
	public static void pose(PlayerModel m) {
		float t = progress();
		float up = (float) ease(t / (RISE_END * 0.6));
		float slam = (float) ease((t - RISE_END) / (SLAM_END - RISE_END));
		float back = (float) ease((t - OUT_START) / (1 - OUT_START));
		float raise = -3.0F * up;
		float arm = (raise + (-0.55F - raise) * slam) * (1 - back);
		m.rightArm.xRot = arm;
		m.rightArm.yRot = (-0.15F * (1 - slam)) * (1 - back);
		m.rightArm.zRot = 0.05F * (1 - back);
		m.leftArm.xRot = arm + 0.15F * (1 - back);
		m.leftArm.yRot = (0.55F * up * (1 - slam) + 0.4F * slam) * (1 - back);
		m.leftArm.zRot = -0.05F * (1 - back);
		m.body.xRot = (-0.18F * up * (1 - slam) + 0.42F * slam) * (1 - back);
		m.head.xRot = (-0.25F * up * (1 - slam) + 0.5F * slam) * (1 - back);
		// gambe raccolte in aria, piegate all'atterraggio
		float air = t < SLAM_END ? up : 0;
		m.rightLeg.xRot = -0.6F * air + 0.35F * slam * (1 - back);
		m.leftLeg.xRot = 0.3F * air - 0.25F * slam * (1 - back);
	}

	/** Nessuna banda o velo sullo schermo: l'immagine resta intera. */
	public static void renderHud(GuiGraphics g, DeltaTracker delta) {
	}
}