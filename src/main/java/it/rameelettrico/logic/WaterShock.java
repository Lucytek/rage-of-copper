package it.rameelettrico.logic;

import it.rameelettrico.ModSounds;
import it.rameelettrico.net.ShockPayload;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Colpire con un'arma infusa stando in acqua: la scossa si propaga nell'acqua per 7 blocchi.
 * Ogni mob in acqua entro 7 blocchi prende 1 danno, e lo prende anche chi ha colpito.
 * Effetto: onde azzurre che si allargano sulla superficie, scariche che corrono sull'acqua a raggiera e verso ogni mob colpito.
 */
public final class WaterShock {
	public static final double RADIUS = 7.0;
	public static final float DAMAGE = 1.0F;

	private WaterShock() {}

	/** Altezza della superficie dell'acqua sopra il punto. */
	private static double surface(ServerLevel level, BlockPos p) {
		BlockPos q = p;
		int n = 0;
		while (n++ < 24 && level.getFluidState(q.above()).is(FluidTags.WATER)) q = q.above();
		return q.getY() + 0.9;
	}

	private static boolean water(ServerLevel level, Vec3 p) {
		BlockPos b = BlockPos.containing(p.x, p.y - 0.2, p.z);
		return level.getFluidState(b).is(FluidTags.WATER);
	}

	public static void discharge(ServerLevel level, Player player) {
		if (!player.isInWater()) return;
		Vec3 me = player.position();
		double sy = surface(level, player.blockPosition());
		Vec3 c = new Vec3(me.x, sy, me.z);
		RandomSource r = level.getRandom();

		// tre onde che si allargano sulla superficie, una dopo l'altra
		Effects.flash(level, c, 2.2F, Effects.RGB_CYAN, 8);
		for (int k = 0; k < 3; k++) {
			int kk = k;
			Sched.later(k * 5, () -> Effects.wave(level, c.add(0, 0.02 * kk, 0), (float) RADIUS, kk == 1 ? Effects.RGB_DEEP : Effects.RGB_CYAN, 22));
		}
		Effects.sound(level, c, ModSounds.ZAP_HEAVY, 0.9F, 1.4F);
		Sched.later(6, () -> Effects.sound(level, c, ModSounds.ZAP_SMALL, 0.7F, 1.6F));

		// scariche che corrono sull'acqua a raggiera, a zig-zag, fermandosi dove finisce l'acqua
		// tre ondate di scariche: crescono dal centro verso fuori, a raggiera, sempre sulla superficie
		for (int k = 0; k < 42; k++) {
			double a0 = (k % 14) * Math.PI * 2 / 14 + r.nextDouble() * 0.35;
			Sched.later((k / 14) * 5 + (k % 2), () -> {
				Vec3[] pts = new Vec3[8];
				int n = 0;
				double a = a0;
				Vec3 p = c;
				pts[n++] = p;
				for (int s = 1; s < pts.length; s++) {
					a += (r.nextDouble() - 0.5) * 0.9;
					Vec3 q = p.add(Math.cos(a) * RADIUS / 7.0, 0, Math.sin(a) * RADIUS / 7.0);
					if (!water(level, q)) break;
					pts[n++] = q;
					p = q;
				}
				if (n < 2) return;
				Vec3[] path = java.util.Arrays.copyOf(pts, n);
				Effects.path(level, path, 0.08F, Effects.RGB_CYAN, 12, 0.9F, false, 6);
				// piccolo lampo dove la scarica si ferma
				Effects.flash(level, path[path.length - 1], 0.35F, Effects.RGB_CYAN, 5);
			});
		}

		// scossa ai mob in acqua (e a chi ha colpito)
		List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, new AABB(me, me).inflate(RADIUS, 4, RADIUS),
			e -> e.isAlive() && e != player && e.isInWater() && e.position().distanceTo(me) <= RADIUS);
		for (LivingEntity e : hit) {
			double d = e.position().distanceTo(me);
			Sched.later((int) (d / 2.5), () -> {
				if (!e.isAlive()) return;
				Effects.bolt(level, c, Effects.chest(e), 0.06F, Effects.RGB_CYAN, 5, 1F, 1, 1);
				Effects.sparks(level, Effects.chest(e), 8, 0.25);
				e.invulnerableTime = 0;
				e.hurtServer(level, level.damageSources().lightningBolt(), DAMAGE);
				if (e instanceof ServerPlayer sp) ServerPlayNetworking.send(sp, new ShockPayload(10));
			});
		}
		Sched.later(1, () -> {
			player.invulnerableTime = 0;
			player.hurtServer(level, level.damageSources().lightningBolt(), DAMAGE);
			if (player instanceof ServerPlayer sp) ServerPlayNetworking.send(sp, new ShockPayload(10));
		});
	}
}