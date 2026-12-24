package it.rameelettrico.logic;

import it.rameelettrico.ModSounds;
import it.rameelettrico.item.Infused;
import it.rameelettrico.net.ShockPayload;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Attacco in carica della lancia: tieni premuto il tasto destro per 1,5 secondi, al massimo parte un suono
 * riconoscibile e l'animazione finale; rilasciando, la lancia scatta in avanti, attraversa 2 bersagli
 * e richiama un fulmine speciale a danno doppio che scuote anche i mob entro 3 blocchi. Costa 5 lingotti.
 */
public final class SpearLogic {
	public static final int FULL = 30;
	private static final double REACH = 6.0;

	private SpearLogic() {}

	public static void emptyFeedback(Player player) {
		if (player.level() instanceof ServerLevel sl) HitLogic.emptyFeedback(sl, player);
	}

	private static Vec3 tip(Player p) {
		return p.getEyePosition().add(p.getLookAngle().scale(1.2)).add(0, -0.25, 0);
	}

	public static void tick(ItemStack stack, ServerLevel level, Player player, int used) {
		Vec3 tip = tip(player);
		if (used < FULL) {
			// la carica cresce: scintille sempre più fitte sulla punta e un ronzio che sale
			float k = used / (float) FULL;
			if (used % 3 == 0) for (int i = 0; i < 1 + (int) (k * 2); i++) Effects.bolt(level, tip, tip.add((level.getRandom().nextDouble() - 0.5) * 0.7, (level.getRandom().nextDouble() - 0.5) * 0.7, (level.getRandom().nextDouble() - 0.5) * 0.7), 0.03F + k * 0.03F, Effects.RGB_CYAN, 3, 0.9F, 0);
			if (used % 6 == 0) Effects.sound(level, player, ModSounds.ZAP_SMALL, 0.25F + k * 0.3F, 0.8F + k * 0.9F);
			return;
		}
		if (used == FULL) {
			// carica piena: suono riconoscibile, anello a terra, lampo sulla punta
			Effects.sound(level, player, ModSounds.CHARGE_FULL, 1.0F, 1.0F);
			Effects.sparks(level, tip, 40, 0.3);
			Effects.ring(level, player.position(), 2.0);
			Sched.later(3, () -> Effects.ring(level, player.position(), 3.0));
		}
		// a piena carica: sfera che pulsa, archi verso terra, scintille in orbita attorno alla punta
		if (used % 2 == 0) {
			double a = used * 0.6;
			Vec3[] orbit = new Vec3[9];
			for (int i = 0; i < orbit.length; i++) {
				double b = a + i * Math.PI * 2 / orbit.length;
				orbit[i] = tip.add(Math.cos(b) * 0.45, Math.sin(b * 2 + a) * 0.15, Math.sin(b) * 0.45);
			}
			Effects.path(level, orbit, 0.04F, Effects.RGB_CYAN, 3, 0.5F, true);
			for (int i = 0; i < 2; i++) Effects.bolt(level, tip, tip.add((level.getRandom().nextDouble() - 0.5) * 0.6, (level.getRandom().nextDouble() - 0.5) * 0.6, (level.getRandom().nextDouble() - 0.5) * 0.6), 0.05F, Effects.RGB_WHITE, 3, 1F, 0);
		}
		if (used % 7 == 0) Effects.arc(level, tip, player.position().add((level.getRandom().nextDouble() - 0.5) * 2, 0, (level.getRandom().nextDouble() - 0.5) * 2), 0.5);
		if (used % 10 == 0) Effects.sound(level, player, ModSounds.ZAP_SMALL, 0.3F, 1.8F);
	}

	public static void release(ItemStack stack, ServerLevel level, Player player, int used) {
		if (used < FULL || !(stack.getItem() instanceof Infused inf)) return;
		if (Charge.get(stack) <= 0) {
			HitLogic.emptyFeedback(level, player);
			return;
		}
		List<LivingEntity> targets = targets(level, player);
		int ingots = Copper.count(player);
		float base = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);

		if (ingots <= 0) {
			HitLogic.actionbar(player, Component.literal("Niente rame nell'inventario: l'arma fa solo 1 di danno.").withStyle(ChatFormatting.RED));
			if (!targets.isEmpty()) targets.get(0).hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
			return;
		}
		if (ingots < 5) {
			HitLogic.actionbar(player, Component.literal("Solo " + ingots + (ingots == 1 ? " lingotto" : " lingotti") + ": la carica ne vuole 5, parte un colpo normale.").withStyle(ChatFormatting.GOLD));
			if (!targets.isEmpty()) {
				LivingEntity t = targets.get(0);
				if (t.hurtServer(level, level.damageSources().playerAttack(player), base)) {
					Copper.take(player, 1);
					Charge.drainHits(stack, 1);
					Effects.sparks(level, Effects.chest(t), 14, 0.3);
					Effects.sound(level, t, ModSounds.ZAP, 0.8F, 1.0F);
				}
			}
			return;
		}

		Copper.take(player, 5);
		Charge.drainHits(stack, 1);
		stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);

		// scatto in avanti
		Vec3 look = player.getLookAngle();
		player.setDeltaMovement(look.x * 1.8, Math.max(0.1, look.y * 0.5), look.z * 1.8);
		player.hurtMarked = true;
		Effects.sound(level, player, ModSounds.SPEAR_RELEASE, 1.0F, 1.0F);
		Vec3 from = tip(player);
		Effects.arc(level, from, from.add(look.scale(REACH)), 0.25);

		if (targets.isEmpty()) return;
		LivingEntity first = targets.get(0);
		for (int i = 0; i < targets.size(); i++) {
			LivingEntity t = targets.get(i);
			Sched.later(2 + i * 3, () -> {
				if (!t.isAlive()) return;
				// fulmine speciale: danno doppio
				Effects.visualLightning(level, t.position());
				Effects.sparks(level, Effects.chest(t), 40, 0.45);
				t.invulnerableTime = 0;
				t.hurtServer(level, level.damageSources().playerAttack(player), base * 2);
				if (t instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new ShockPayload(28));
			});
		}
		// campo elettrico a terra attorno a te: raggio 3 blocchi, ti segue mentre ti muovi
		Sched.later(4, () -> field(level, player, targets, base));
	}

	public static final double FIELD_RADIUS = 3.0;
	public static final int FIELD_TICKS = 50;

	/**
	 * Campo elettrico sul terreno, raggio 3 blocchi, per 2,5 secondi:
	 * appena nasce fa il danno base a tutti i nemici dentro, poi una scossa da 2 ogni mezzo secondo.
	 */
	private static void field(ServerLevel level, Player player, List<LivingEntity> pierced, float base) {
		Vec3 start = player.position();
		Effects.flash(level, start.add(0, 0.1, 0), 2.6F, Effects.RGB_CYAN, 8);
		Effects.wave(level, start, (float) FIELD_RADIUS, Effects.RGB_CYAN, 10);
		Effects.sound(level, start, ModSounds.ZAP_HEAVY, 1.0F, 1.2F);
		for (LivingEntity o : inField(level, player, start)) {
			if (pierced.contains(o)) continue;
			Effects.arc(level, start.add(0, 0.2, 0), Effects.chest(o), 0.4);
			o.invulnerableTime = 0;
			o.hurtServer(level, level.damageSources().playerAttack(player), base);
			if (o instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new ShockPayload(20));
		}
		Sched.repeat(FIELD_TICKS / 2, 2, step -> {
			int t = step * 2;
			if (!player.isAlive()) return;
			Vec3 c = player.position();
			var r = level.getRandom();
			// scariche che strisciano sul terreno dentro il cerchio
			for (int i = 0; i < 2; i++) {
				double a1 = r.nextDouble() * Math.PI * 2, d1 = 1.0 + r.nextDouble() * (FIELD_RADIUS - 1.0);
				double a2 = a1 + (r.nextDouble() - 0.5) * 2.2, d2 = 1.0 + r.nextDouble() * (FIELD_RADIUS - 1.0);
				Vec3 p1 = c.add(Math.cos(a1) * d1, 0.08, Math.sin(a1) * d1), p2 = c.add(Math.cos(a2) * d2, 0.08, Math.sin(a2) * d2);
				Effects.bolt(level, p1, p2, 0.06F, Effects.RGB_CYAN, 4, 0.9F, 1, 1);
			}
			if (t % 10 == 0) {
				Effects.wave(level, c, (float) FIELD_RADIUS, Effects.RGB_DEEP, 10);
				// bordo del campo sempre visibile
				Vec3[] rim = new Vec3[24];
				for (int i = 0; i < rim.length; i++) {
					double a = i * Math.PI * 2 / rim.length;
					rim[i] = c.add(Math.cos(a) * FIELD_RADIUS, 0.1, Math.sin(a) * FIELD_RADIUS);
				}
				Effects.path(level, rim, 0.07F, Effects.RGB_CYAN, 11, 0.4F, true);
				for (LivingEntity o : inField(level, player, c)) {
					Effects.bolt(level, c.add(Math.cos(t) * 1.2, 0.1, Math.sin(t) * 1.2), Effects.chest(o), 0.07F, Effects.RGB_CYAN, 5, 1F, 1, 1);
					o.invulnerableTime = 0;
					o.hurtServer(level, level.damageSources().playerAttack(player), 2.0F);
					if (o instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new ShockPayload(10));
				}
				Effects.sound(level, c, ModSounds.ZAP_SMALL, 0.6F, 0.9F + r.nextFloat() * 0.4F);
			}
		});
	}

	private static List<LivingEntity> inField(ServerLevel level, Player player, Vec3 c) {
		AABB box = new AABB(c, c).inflate(FIELD_RADIUS, 2.0, FIELD_RADIUS);
		return level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player
			&& !(e instanceof net.minecraft.world.entity.OwnableEntity own && player.equals(own.getOwner()))
			&& Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= FIELD_RADIUS);
	}

	/** Fino a 2 creature lungo la linea di mira, dalla più vicina. */
	private static List<LivingEntity> targets(ServerLevel level, Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(REACH));
		AABB box = new AABB(eye, end).inflate(1.0);
		return level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && e.isPickable()
				&& e.getBoundingBox().inflate(0.4).clip(eye, end).isPresent())
			.stream()
			.sorted(Comparator.comparingDouble(e -> e.distanceToSqr(eye)))
			.limit(2)
			.toList();
	}
}
