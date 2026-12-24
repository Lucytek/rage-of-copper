package it.rameelettrico.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.rameelettrico.net.FxPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;

/**
 * Disegna tutti gli effetti elettrici della mod come geometria luminosa (luce additiva, come il fulmine vanilla):
 * <ul>
 * <li>linee: fulmini frastagliati a tre strati che scoccano dalla sorgente, ramificano, sfarfallano e lasciano una scia;</li>
 * <li>lampi: bagliori sfumati che esplodono e svaniscono;</li>
 * <li>onde d'urto: anelli sfumati a terra che si allargano, col bordo elettrico;</li>
 * <li>scintille: scie che schizzano via e ricadono.</li>
 * </ul>
 * Animato con il tempo parziale del frame, quindi fluido anche oltre i 20 tick al secondo.
 */
public final class BoltRenderer {
	private static final class Fx {
		final FxPayload p;
		final Vec3 c;
		int age;

		Fx(FxPayload p) {
			this.p = p;
			this.c = new Vec3(p.pts()[0], p.pts()[1], p.pts()[2]);
		}
	}

	private static final List<Fx> ACTIVE = new ArrayList<>();
	private static final int MAX = 700;

	private BoltRenderer() {}

	public static void add(FxPayload p) {
		if (p.pts().length < 3 || (p.kind() == FxPayload.LINE && p.pts().length < 6)) return;
		if (ACTIVE.size() >= MAX) ACTIVE.remove(0);
		Fx f = new Fx(p);
		ACTIVE.add(f);
		// fulmini grossi vicini: lampo bianco su tutto lo schermo
		Minecraft mc = Minecraft.getInstance();
		if (p.kind() == FxPayload.LINE && p.width() >= 0.3F && mc.player != null && !CinematicCamera.active()) {
			double d = mc.player.position().distanceTo(new Vec3(p.pts()[3], p.pts()[4], p.pts()[5]));
			if (d < 40) ShockOverlay.flash((float) (1 - d / 40));
		}
	}

	public static void tick() {
		ACTIVE.removeIf(f -> ++f.age > f.p.life());
	}

	public static void clear() {
		ACTIVE.clear();
	}

	public static void render(SubmitCustomGeometryEvent event) {
		if (ACTIVE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		Vec3 cam = mc.gameRenderer.mainCamera().position();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		List<Fx> snapshot = new ArrayList<>(ACTIVE);
		PoseStack ps = event.getPoseStack();
		ps.pushPose();
		event.getSubmitNodeCollector().submitCustomGeometry(ps, GlowRender.GLOW, (pose, vc) -> {
			Matrix4f m = pose.pose();
			for (Fx f : snapshot) {
				float age = Math.min(f.p.life(), f.age + pt);
				switch (f.p.kind()) {
					case FxPayload.FLASH -> drawFlash(f, age, m, vc, cam);
					case FxPayload.WAVE -> drawWave(f, age, m, vc, cam);
					case FxPayload.SPARKS -> drawSparks(f, age, m, vc, cam);
					default -> drawLine(f, age, m, vc, cam);
				}
			}
		});
		ps.popPose();
	}

	private static float r(int c) { return ((c >> 16) & 255) / 255F; }
	private static float g(int c) { return ((c >> 8) & 255) / 255F; }
	private static float b(int c) { return (c & 255) / 255F; }

	// ---------- fulmini ----------

	private static void drawLine(Fx f, float age, Matrix4f m, VertexConsumer vc, Vec3 cam) {
		FxPayload p = f.p;
		float life = Math.max(1, p.life());
		float k = age / life;
		// subito accecante, poi si spegne in fretta lasciando una scia azzurra
		float fade = k < 0.25F ? 1F : (float) Math.pow(1 - (k - 0.25F) / 0.75F, 1.6);
		RandomSource rr = RandomSource.create(p.seed() * 31L + (f.age / 2) * 7919L);
		if (k > 0.3F && rr.nextFloat() < 0.2F) fade *= 0.3F; // sfarfallio
		if (fade <= 0.01F) return;

		List<Vec3> ctrl = new ArrayList<>();
		float[] a = p.pts();
		for (int i = 0; i + 2 < a.length; i += 3) ctrl.add(new Vec3(a[i], a[i + 1], a[i + 2]));
		if (p.closed()) ctrl.add(ctrl.get(0));

		// la forma cambia ogni 2 tick, ma il tronco resta riconoscibile (stesso seme di base)
		RandomSource shape = RandomSource.create(p.seed() + (f.age / 2) * 104729L);
		List<Vec3> line = new ArrayList<>();
		line.add(ctrl.get(0));
		for (int i = 0; i + 1 < ctrl.size(); i++) {
			Vec3 s = ctrl.get(i), e = ctrl.get(i + 1);
			double len = s.distanceTo(e);
			jag(line, s, e, p.jag() * Math.max(0.03, Math.min(1.8, len * 0.16)), 0, shape);
		}
		// scocca: la punta avanza dalla sorgente al bersaglio
		if (p.reveal() > 0 && age < p.reveal()) {
			int keep = Math.max(2, (int) Math.ceil(line.size() * (age / p.reveal())));
			line = new ArrayList<>(line.subList(0, Math.min(line.size(), keep)));
			drawFlashAt(line.get(line.size() - 1), p.width() * 4F, p.color(), 0.9F, m, vc, cam);
		}
		float w = p.width() * (k < 0.15F ? 1.35F : 1F);
		strip(line, m, vc, cam, w, p.color(), fade, !p.closed());

		// ramificazioni
		if (p.count() > 0 && line.size() > 4) {
			double total = 0;
			for (int i = 1; i < line.size(); i++) total += line.get(i).distanceTo(line.get(i - 1));
			RandomSource br = RandomSource.create(p.seed() * 17L + (f.age / 2) * 31L);
			for (int bI = 0; bI < p.count(); bI++) {
				int idx = (int) (line.size() * (0.1 + br.nextFloat() * 0.75));
				Vec3 start = line.get(idx);
				Vec3 dir = line.get(Math.min(line.size() - 1, idx + 1)).subtract(line.get(Math.max(0, idx - 1))).normalize();
				Vec3 rnd = new Vec3(br.nextDouble() - 0.5, br.nextDouble() - 0.5, br.nextDouble() - 0.5).normalize();
				Vec3 bd = dir.add(rnd.scale(1.0)).normalize();
				double bl = total * (0.1 + br.nextDouble() * 0.25);
				List<Vec3> twig = new ArrayList<>();
				twig.add(start);
				jag(twig, start, start.add(bd.scale(bl)), p.jag() * bl * 0.22, 0, br);
				strip(twig, m, vc, cam, w * 0.45F, p.color(), fade * 0.75F, true);
			}
		}
		// lampo dove colpisce, finché il fulmine è acceso
		if ((p.reveal() == 0 || age >= p.reveal()) && !p.closed() && p.width() >= 0.06F) {
			drawFlashAt(ctrl.get(ctrl.size() - 1), p.width() * 5F, p.color(), fade * 0.7F, m, vc, cam);
		}
	}

	/** Spostamento del punto medio: la forma a zig-zag dei fulmini veri. */
	private static void jag(List<Vec3> out, Vec3 a, Vec3 b, double amp, int depth, RandomSource r) {
		double len = a.distanceTo(b);
		if (depth > 7 || len < 0.16 || amp < 0.004) {
			out.add(b);
			return;
		}
		Vec3 mid = a.add(b).scale(0.5);
		Vec3 d = b.subtract(a).normalize();
		Vec3 rnd = new Vec3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5);
		Vec3 perp = rnd.subtract(d.scale(rnd.dot(d)));
		mid = mid.add(perp.scale(amp * 2));
		jag(out, a, mid, amp * 0.55, depth + 1, r);
		jag(out, mid, b, amp * 0.55, depth + 1, r);
	}

	/** Striscia rivolta verso la camera: alone largo, corpo colorato, nucleo bianco. La luce si somma. */
	private static void strip(List<Vec3> line, Matrix4f m, VertexConsumer vc, Vec3 cam, float width, int color, float fade, boolean taper) {
		float cr = r(color), cg = g(color), cb = b(color);
		layer(line, m, vc, cam, width * 6F, cr, cg, cb, 0.07F * fade, taper);
		layer(line, m, vc, cam, width * 2.6F, cr, cg, cb, 0.22F * fade, taper);
		layer(line, m, vc, cam, width * 1.2F, cr * 0.6F + 0.4F, cg * 0.6F + 0.4F, cb * 0.6F + 0.4F, 0.6F * fade, taper);
		layer(line, m, vc, cam, width * 0.45F, 1F, 1F, 1F, 0.95F * fade, taper);
	}

	private static void layer(List<Vec3> line, Matrix4f m, VertexConsumer vc, Vec3 cam, float width, float r, float g, float b, float alpha, boolean taper) {
		int n = line.size();
		if (n < 2) return;
		float hw = width * 0.5F;
		Vec3[] pts = new Vec3[n];
		Vec3[] sides = new Vec3[n];
		for (int i = 0; i < n; i++) pts[i] = line.get(i).subtract(cam);
		for (int i = 0; i < n; i++) {
			Vec3 dir = pts[Math.min(n - 1, i + 1)].subtract(pts[Math.max(0, i - 1)]);
			Vec3 side = dir.cross(pts[i]);
			double sl = side.length();
			sides[i] = sl < 1e-6 ? (i > 0 ? sides[i - 1] : new Vec3(0, hw, 0)) : side.scale(hw / sl);
		}
		for (int i = 0; i + 1 < n; i++) {
			float t0 = taper ? taper(i, n) : 1F, t1 = taper ? taper(i + 1, n) : 1F;
			// sfumato sui bordi: centro pieno, bordi trasparenti
			Vec3 a0 = pts[i].add(sides[i].scale(t0)), b0 = pts[i].subtract(sides[i].scale(t0));
			Vec3 a1 = pts[i + 1].add(sides[i + 1].scale(t1)), b1 = pts[i + 1].subtract(sides[i + 1].scale(t1));
			quadGrad(m, vc, a0, pts[i], pts[i + 1], a1, r, g, b, 0F, alpha, alpha, 0F);
			quadGrad(m, vc, pts[i], b0, b1, pts[i + 1], r, g, b, alpha, 0F, 0F, alpha);
		}
	}

	private static float taper(int i, int n) {
		if (n <= 3) return 1F;
		float k = Math.min(i, n - 1 - i) / (float) Math.max(1, Math.min(3, n / 4));
		return Math.max(0.2F, Math.min(1F, k));
	}

	// ---------- lampi ----------

	private static void drawFlash(Fx f, float age, Matrix4f m, VertexConsumer vc, Vec3 cam) {
		float k = age / Math.max(1, f.p.life());
		float size = f.p.width() * (0.6F + 0.6F * (float) Math.sqrt(k));
		float alpha = (float) Math.pow(1 - k, 2);
		drawFlashAt(f.c, size, f.p.color(), alpha, m, vc, cam);
	}

	/** Bagliore rotondo sfumato rivolto alla camera, con un nucleo bianco e un raggio a croce. */
	private static void drawFlashAt(Vec3 c, float radius, int color, float alpha, Matrix4f m, VertexConsumer vc, Vec3 cam) {
		if (alpha <= 0.01F || radius <= 0.01F) return;
		Vec3 p = c.subtract(cam);
		Vec3 fwd = p.normalize();
		Vec3 right = fwd.cross(new Vec3(0, 1, 0));
		if (right.lengthSqr() < 1e-6) right = new Vec3(1, 0, 0);
		right = right.normalize();
		Vec3 up = right.cross(fwd).normalize();
		float cr = r(color), cg = g(color), cb = b(color);
		disc(m, vc, p, right, up, radius, cr, cg, cb, 0.55F * alpha);
		disc(m, vc, p, right, up, radius * 0.35F, 1F, 1F, 1F, 0.9F * alpha);
		// raggi a croce, tipo riflesso dell'obiettivo
		Vec3 diag1 = right.add(up).normalize(), diag2 = right.subtract(up).normalize();
		ray(m, vc, p, right, up, radius * 1.8F, radius * 0.06F, cr, cg, cb, 0.5F * alpha);
		ray(m, vc, p, up, right, radius * 1.3F, radius * 0.05F, cr, cg, cb, 0.35F * alpha);
		ray(m, vc, p, diag1, diag2, radius * 0.8F, radius * 0.04F, cr, cg, cb, 0.25F * alpha);
		ray(m, vc, p, diag2, diag1, radius * 0.8F, radius * 0.04F, cr, cg, cb, 0.25F * alpha);
	}

	private static void disc(Matrix4f m, VertexConsumer vc, Vec3 c, Vec3 right, Vec3 up, float rad, float r, float g, float b, float alpha) {
		int seg = 20;
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			Vec3 e0 = c.add(right.scale(Math.cos(a0) * rad)).add(up.scale(Math.sin(a0) * rad));
			Vec3 e1 = c.add(right.scale(Math.cos(a1) * rad)).add(up.scale(Math.sin(a1) * rad));
			quadGrad(m, vc, c, e0, e1, c, r, g, b, alpha, 0F, 0F, alpha);
		}
	}

	private static void ray(Matrix4f m, VertexConsumer vc, Vec3 c, Vec3 along, Vec3 across, float len, float w, float r, float g, float b, float alpha) {
		Vec3 a = c.add(along.scale(len)), z = c.subtract(along.scale(len)), s = across.scale(w);
		// luce piena al centro, che sfuma verso le punte e verso i lati
		quadGrad(m, vc, c, z, c.add(s), a, r, g, b, alpha, 0F, 0F, 0F);
		quadGrad(m, vc, c, a, c.subtract(s), z, r, g, b, alpha, 0F, 0F, 0F);
	}

	// ---------- onde d'urto ----------

	private static void drawWave(Fx f, float age, Matrix4f m, VertexConsumer vc, Vec3 cam) {
		float k = age / Math.max(1, f.p.life());
		float ease = 1F - (float) Math.pow(1 - k, 3);
		float rad = f.p.width() * (0.15F + 0.85F * ease);
		float alpha = (float) Math.pow(1 - k, 1.4);
		float band = Math.max(0.25F, f.p.width() * 0.22F);
		Vec3 c = f.c.add(0, 0.06, 0).subtract(cam);
		float cr = r(f.p.color()), cg = g(f.p.color()), cb = b(f.p.color());
		int seg = Math.max(28, (int) (f.p.width() * 14));
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			Vec3 d0 = new Vec3(Math.cos(a0), 0, Math.sin(a0)), d1 = new Vec3(Math.cos(a1), 0, Math.sin(a1));
			Vec3 in0 = c.add(d0.scale(Math.max(0, rad - band))), in1 = c.add(d1.scale(Math.max(0, rad - band)));
			Vec3 mid0 = c.add(d0.scale(rad)), mid1 = c.add(d1.scale(rad));
			Vec3 out0 = c.add(d0.scale(rad + band * 0.35)), out1 = c.add(d1.scale(rad + band * 0.35));
			quadGrad(m, vc, in0, mid0, mid1, in1, cr, cg, cb, 0F, 0.5F * alpha, 0.5F * alpha, 0F);
			quadGrad(m, vc, mid0, out0, out1, mid1, cr, cg, cb, 0.5F * alpha, 0F, 0F, 0.5F * alpha);
		}
		// bordo elettrico frastagliato che corre sull'onda
		RandomSource rr = RandomSource.create(f.p.seed() + (f.age / 2) * 7919L);
		List<Vec3> rim = new ArrayList<>();
		int rs = Math.max(16, (int) (rad * 10));
		for (int i = 0; i <= rs; i++) {
			double a = i * Math.PI * 2 / rs;
			double jr = rad + (i == rs ? 0 : (rr.nextDouble() - 0.5) * band * 0.6);
			rim.add(f.c.add(Math.cos(a) * jr, 0.08 + rr.nextDouble() * 0.12 * (1 - k), Math.sin(a) * jr));
		}
		rim.set(rs, rim.get(0));
		strip(rim, m, vc, cam, 0.06F, f.p.color(), alpha, false);
	}

	// ---------- scintille ----------

	private static void drawSparks(Fx f, float age, Matrix4f m, VertexConsumer vc, Vec3 cam) {
		RandomSource r = RandomSource.create(f.p.seed());
		float life = Math.max(1, f.p.life());
		float speed = f.p.width();
		// le scintille lente si guardano da vicino (piccone): devono essere sottili
		float thick = speed < 0.1F ? 0.007F : 0.035F;
		for (int i = 0; i < f.p.count(); i++) {
			Vec3 v = new Vec3(r.nextDouble() - 0.5, r.nextDouble() * 0.9 - 0.2, r.nextDouble() - 0.5).normalize().scale(speed * (0.5 + r.nextDouble()));
			float own = life * (0.5F + r.nextFloat() * 0.5F);
			if (age > own) continue;
			float a = (float) Math.pow(1 - age / own, 1.5);
			Vec3 p1 = sparkPos(f.c, v, age), p0 = sparkPos(f.c, v, Math.max(0, age - 1.6F));
			List<Vec3> l = List.of(p0, p0.add(p1).scale(0.5), p1);
			strip(l, m, vc, cam, thick, f.p.color(), a, true);
		}
	}

	private static Vec3 sparkPos(Vec3 c, Vec3 v, float t) {
		// rallenta nell'aria e ricade
		double drag = (1 - Math.pow(0.86, t)) / (1 - 0.86);
		return c.add(v.x * drag, v.y * drag - 0.012 * t * t, v.z * drag);
	}

	// ---------- vertici ----------

	private static void quadGrad(Matrix4f m, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float r, float g, float bl, float aa, float ab, float ac, float ad) {
		if (aa + ab + ac + ad <= 0.004F) return;
		vc.addVertex(m, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, aa);
		vc.addVertex(m, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, ab);
		vc.addVertex(m, (float) c.x, (float) c.y, (float) c.z).setColor(r, g, bl, ac);
		vc.addVertex(m, (float) d.x, (float) d.y, (float) d.z).setColor(r, g, bl, ad);
	}
}
