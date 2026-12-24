package it.rameelettrico.logic;

import it.rameelettrico.ModSounds;
import it.rameelettrico.net.FxPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Effetti elettrici, tutti <b>disegnati</b> dal client (BoltRenderer): fulmini che scoccano, lampi di luce,
 * onde d'urto, scintille. Nessuna particella. Il server manda solo cosa disegnare e dove.
 */
public final class Effects {
	public static final int RGB_CYAN = 0x5FF2FF;
	public static final int RGB_DEEP = 0x2A9DFF;
	public static final int RGB_WHITE = 0xD8FFFF;
	public static final int RGB_FIRE = 0xFF7A2A;
	private static final double RANGE = 96;

	private Effects() {}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void sound(ServerLevel level, Entity at, SoundEvent sound, float volume, float pitch) {
		sound(level, at.position(), sound, volume, pitch);
	}

	public static Vec3 chest(Entity e) {
		return e.position().add(0, e.getBbHeight() * 0.55, 0);
	}

	public static Vec3 center(BlockPos pos) {
		return Vec3.atCenterOf(pos);
	}

	// ---------- invio ----------

	private static void send(ServerLevel level, Vec3 near, FxPayload p) {
		for (ServerPlayer pl : level.players()) {
			if (pl.position().distanceToSqr(near) < RANGE * RANGE) ServerPlayNetworking.send(pl, p);
		}
	}

	private static float[] pts(Vec3... v) {
		float[] f = new float[v.length * 3];
		for (int i = 0; i < v.length; i++) {
			f[i * 3] = (float) v[i].x;
			f[i * 3 + 1] = (float) v[i].y;
			f[i * 3 + 2] = (float) v[i].z;
		}
		return f;
	}

	private static int seed(ServerLevel level) {
		return level.getRandom().nextInt();
	}

	// ---------- primitive ----------

	/** Fulmine da a a b che "scocca" in {@code reveal} tick. */
	public static void bolt(ServerLevel level, Vec3 a, Vec3 b, float width, int color, int life, float jag, int branches, int reveal) {
		send(level, a, new FxPayload(FxPayload.LINE, pts(a, b), color, life, width, jag, branches, false, reveal, seed(level)));
	}

	public static void bolt(ServerLevel level, Vec3 a, Vec3 b, float width, int color, int life, float jag, int branches) {
		bolt(level, a, b, width, color, life, jag, branches, 0);
	}

	/** Linea spezzata qualsiasi (mezzaluna, spirale, anello...). */
	public static void path(ServerLevel level, Vec3[] points, float width, int color, int life, float jag, boolean closed, int reveal) {
		send(level, points[0], new FxPayload(FxPayload.LINE, pts(points), color, life, width, jag, 0, closed, reveal, seed(level)));
	}

	public static void path(ServerLevel level, Vec3[] points, float width, int color, int life, float jag, boolean closed) {
		path(level, points, width, color, life, jag, closed, 0);
	}

	/** Lampo di luce: un bagliore sfumato che esplode e svanisce. */
	public static void flash(ServerLevel level, Vec3 at, float radius, int color, int life) {
		send(level, at, new FxPayload(FxPayload.FLASH, pts(at), color, life, radius, 0, 0, false, 0, seed(level)));
	}

	/** Onda d'urto a terra che si allarga, con il bordo elettrico. */
	public static void wave(ServerLevel level, Vec3 at, float radius, int color, int life) {
		send(level, at, new FxPayload(FxPayload.WAVE, pts(at), color, life, radius, 0.5F, 0, false, 0, seed(level)));
	}

	/** Scintille disegnate: scie luminose che schizzano via e ricadono. */
	public static void sparks(ServerLevel level, Vec3 at, int count, double spread) {
		int n = Math.max(2, Math.min(28, count));
		send(level, at, new FxPayload(FxPayload.SPARKS, pts(at), RGB_CYAN, 14, (float) Math.max(0.12, spread * 0.6), 0, n, false, 0, seed(level)));
	}

	public static void spark(ServerLevel level, Vec3 at) {
		sparks(level, at, 4, 0.2);
		flash(level, at, 0.35F, RGB_CYAN, 4);
	}

	// ---------- effetti composti ----------

	/** Arco elettrico da a a b: scocca, lampo dove arriva. */
	public static void arc(ServerLevel level, Vec3 a, Vec3 b, double jitter) {
		bolt(level, a, b, 0.08F, RGB_CYAN, 6, (float) Math.min(1, 0.4 + jitter), 1, 2);
		flash(level, b, 0.45F, RGB_CYAN, 5);
	}

	/** Fulmine che cade dall'alto su un punto (piccone, drop triplo). */
	public static void strike(ServerLevel level, Vec3 to, double height) {
		RandomSource r = level.getRandom();
		Vec3 from = to.add((r.nextDouble() - 0.5) * 1.5, height, (r.nextDouble() - 0.5) * 1.5);
		bolt(level, from, to, 0.13F, RGB_CYAN, 8, 1F, 2, 2);
		flash(level, to, 0.9F, RGB_CYAN, 7);
		wave(level, to.add(0, -0.45, 0), 1.4F, RGB_CYAN, 8);
		sparks(level, to, 10, 0.3);
	}

	/** Grande fulmine dal cielo, solo visivo: niente danni, fuoco o creeper carichi. */
	/** Fulmine vero di Minecraft (si vede e si sente come quello del temporale), ma senza fuoco e senza danno vanilla. */
	public static void realLightning(ServerLevel level, Vec3 at, net.minecraft.world.entity.player.Player cause) {
		net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (bolt == null) return;
		bolt.snapTo(at.x, at.y, at.z);
		bolt.setVisualOnly(true);
		if (cause instanceof net.minecraft.server.level.ServerPlayer sp) bolt.setCause(sp);
		level.addFreshEntity(bolt);
	}

	public static void visualLightning(ServerLevel level, Vec3 at) {
		RandomSource r = level.getRandom();
		Vec3 from = at.add((r.nextDouble() - 0.5) * 4, 30, (r.nextDouble() - 0.5) * 4);
		bolt(level, from, at, 0.38F, RGB_DEEP, 14, 1F, 7, 3);
		Sched.later(2, () -> bolt(level, from.add(1.5, 0, -1), at, 0.2F, RGB_CYAN, 9, 1F, 3, 1));
		Sched.later(5, () -> bolt(level, from.add(-1, 0, 1.5), at, 0.14F, RGB_WHITE, 6, 1F, 2, 0));
		Sched.later(3, () -> {
			flash(level, at.add(0, 0.6, 0), 3.2F, RGB_CYAN, 10);
			wave(level, at, 5.5F, RGB_CYAN, 14);
			sparks(level, at.add(0, 0.3, 0), 24, 0.7);
		});
		sound(level, at, ModSounds.ZAP_HEAVY, 1.2F, 0.8F);
	}

	/**
	 * Fulmine del martello: sottile e nitido, con un lampo piccolo a terra e l'onda solo sul terreno.
	 * Niente bagliori grandi attorno al mob: il giocatore lì accanto resta ben visibile, non coperto dalla luce.
	 */
	public static void maceStrike(ServerLevel level, Vec3 at) {
		RandomSource r = level.getRandom();
		Vec3 from = at.add((r.nextDouble() - 0.5) * 3, 26, (r.nextDouble() - 0.5) * 3);
		bolt(level, from, at, 0.16F, RGB_DEEP, 10, 1F, 4, 2);
		Sched.later(2, () -> bolt(level, from.add(1.2, 0, -0.8), at, 0.08F, RGB_CYAN, 7, 1F, 2, 1));
		Sched.later(2, () -> {
			flash(level, at.add(0, 0.1, 0), 0.9F, RGB_CYAN, 6);
			wave(level, at, 4.5F, RGB_CYAN, 12);
			sparks(level, at.add(0, 0.2, 0), 14, 0.5);
		});
		sound(level, at, ModSounds.ZAP_HEAVY, 1.2F, 0.8F);
	}

	/** Mezzaluna di fulmini davanti a chi attacca (spada caricata): taglia l'aria da un lato all'altro. */
	public static void crescent(ServerLevel level, Entity attacker, double radius) {
		Vec3 c = chest(attacker);
		float yaw = attacker.getYRot() * ((float) Math.PI / 180F);
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
		for (int ring = 0; ring < 3; ring++) {
			double rad = radius + ring * 0.3;
			Vec3[] p = new Vec3[18];
			for (int i = 0; i < p.length; i++) {
				double a = -1.3 + 2.6 * i / (p.length - 1.0);
				p[i] = c.add(fwd.scale(Math.cos(a) * rad)).add(side.scale(Math.sin(a) * rad)).add(0, Math.sin(a) * 0.4 - 0.1 * ring, 0);
			}
			float w = ring == 0 ? 0.16F : ring == 1 ? 0.09F : 0.05F;
			path(level, p, w, ring == 0 ? RGB_CYAN : RGB_DEEP, 7 - ring, 0.3F + ring * 0.15F, false, 2);
		}
		flash(level, c.add(fwd.scale(radius)), 1.2F, RGB_CYAN, 6);
	}

	/** Catene elettriche attorno alle gambe del bersaglio (Lentezza della spada). */
	public static void chains(ServerLevel level, Entity target, int step) {
		double w = Math.max(0.45, target.getBbWidth() * 0.8);
		for (double y : new double[] {0.2, 0.6}) {
			Vec3[] p = new Vec3[12];
			for (int i = 0; i < p.length; i++) {
				double a = i / (double) p.length * Math.PI * 2 + step * 0.35 * (y < 0.4 ? 1 : -1);
				p[i] = target.position().add(Math.cos(a) * w, y, Math.sin(a) * w);
			}
			path(level, p, 0.06F, RGB_CYAN, 6, 0.4F, true);
		}
	}

	/** Crepa elettrica sul bersaglio (martello, colpo normale): raggi spezzati che partono dal centro. */
	public static void crack(ServerLevel level, Entity target) {
		Vec3 c = chest(target);
		RandomSource r = level.getRandom();
		for (int i = 0; i < 7; i++) {
			double a = i / 7.0 * Math.PI * 2 + r.nextDouble() * 0.6;
			double len = 0.5 + r.nextDouble() * 0.5;
			Vec3 end = c.add(Math.cos(a) * len, Math.sin(a) * len * 1.2, (r.nextDouble() - 0.5) * 0.3);
			bolt(level, c, end, 0.06F, RGB_CYAN, 9, 0.8F, 1, 2);
		}
		flash(level, c, 0.9F, RGB_WHITE, 6);
	}

	/** Anello di energia a terra: onda che si allarga fino a {@code radius}. */
	public static void ring(ServerLevel level, Vec3 at, double radius) {
		wave(level, at, (float) radius, RGB_CYAN, 11);
	}

	/** Spirale che sale (bobina di Tesla). */
	public static void helix(ServerLevel level, Vec3 base, double radius, double height, double turn) {
		Vec3[] p = new Vec3[18];
		for (int i = 0; i < p.length; i++) {
			double k = i / (p.length - 1.0);
			double a = turn + k * Math.PI * 3;
			p[i] = base.add(Math.cos(a) * radius, k * height, Math.sin(a) * radius);
		}
		path(level, p, 0.06F, RGB_CYAN, 4, 0.25F, false, 2);
	}
}
