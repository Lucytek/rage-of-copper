package it.rameelettrico.logic;

import it.rameelettrico.ModSounds;
import it.rameelettrico.item.Infused;
import it.rameelettrico.net.ShockPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Regole dei colpi corpo a corpo.
 * <ul>
 * <li>Carica a zero: l'arma non fa niente (il colpo viene annullato).</li>
 * <li>Niente rame: 1 di danno fisso, nessun effetto, nessun costo.</li>
 * <li>Colpo normale: 1 lingotto e 1 carica (1,7 per l'oro).</li>
 * <li>Colpo caricato (stamina piena): 3 lingotti per spada e ascia. Martello che colpisce un mob cadendo da 3+ blocchi: 5 lingotti e 10 cariche.</li>
 * <li>Lingotti insufficienti per il colpo caricato: parte un colpo normale da 1 lingotto.</li>
 * <li>Colpo a vuoto: non costa niente (i costi si pagano solo quando il colpo va a segno).</li>
 * </ul>
 */
public final class HitLogic {
	public enum Mode { NORMAL, CHARGED, WEAK, NO_COPPER, SMASH }

	private record Ctx(Mode mode, long tick, boolean fallback) {}

	private static final Map<UUID, Ctx> CTX = new HashMap<>();

	private HitLogic() {}

	// ---------- colpo dall'alto del martello: solo colpendo un mob dopo una caduta di almeno 3 blocchi ----------
	public static final double SMASH_HEIGHT = 3.0;
	private static final int GRACE = 7; // tick dopo l'atterraggio in cui il colpo dall'alto vale ancora

	private static final class Fall {
		boolean air;
		double max;      // caduta più lunga del volo in corso
		double landed;   // caduta dell'ultimo atterraggio
		long landTick = -100;
	}

	private static final Map<UUID, Fall> FALL = new HashMap<>();

	private static Fall fall(Player p) {
		return FALL.computeIfAbsent(p.getUUID(), k -> new Fall());
	}

	/** In aria dopo almeno 3 blocchi di caduta, oppure subito dopo essere atterrati da quell'altezza. */
	public static boolean smashReady(Player p) {
		if (p.isFallFlying()) return false;
		if (p.fallDistance >= SMASH_HEIGHT) return true;
		Fall f = fall(p);
		return f.landed >= SMASH_HEIGHT && p.level().getGameTime() - f.landTick <= GRACE;
	}

	private static void tickFall(ServerLevel level) {
		long now = level.getGameTime();
		for (ServerPlayer p : level.players()) {
			Fall f = fall(p);
			if (!p.onGround() && !p.isFallFlying() && !p.getAbilities().flying) {
				f.air = true;
				f.max = Math.max(f.max, p.fallDistance);
			} else if (f.air) {
				f.air = false;
				f.landed = f.max;
				f.max = 0;
				f.landTick = now;
			}
		}
	}

	public static void init() {
		NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
			if (event.getLevel() instanceof ServerLevel sl) tickFall(sl);
		});
		NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
			Player player = event.getEntity();
			if (!(player.level() instanceof ServerLevel sl)) return;
			ItemStack stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof Infused inf)) return;

			if (Charge.get(stack) <= 0) {
				emptyFeedback(sl, player);
				event.setCanceled(true);
				return;
			}

			int ingots = Copper.count(player);
			float strength = player.getAttackStrengthScale(0.5F);
			Mode mode;
			if (ingots <= 0) {
				mode = Mode.NO_COPPER;
			} else {
				mode = switch (inf.kind()) {
					case SWORD -> strength > 0.9F ? Mode.CHARGED : Mode.NORMAL;
					case AXE -> strength > 0.9F ? Mode.CHARGED : Mode.WEAK;
					case MACE -> smashReady(player) ? Mode.SMASH : Mode.NORMAL;
					default -> Mode.NORMAL;
				};
			}
			boolean fallback = false;
			int need = cost(inf.kind(), mode);
			if ((mode == Mode.CHARGED || mode == Mode.SMASH) && ingots < need) {
				mode = Mode.NORMAL;
				fallback = true;
				actionbar(player, Component.literal("Solo " + ingots + (ingots == 1 ? " lingotto" : " lingotti") + ": il colpo caricato ne vuole " + need + ", parte un colpo normale.").withStyle(ChatFormatting.GOLD));
			}
			CTX.put(player.getUUID(), new Ctx(mode, sl.getGameTime(), fallback));
		});
	}

	public static int cost(Infused.Kind kind, Mode mode) {
		return switch (mode) {
			case NO_COPPER -> 0;
			case CHARGED -> 3;
			case SMASH -> 5;
			default -> 1;
		};
	}

	private static Ctx ctxOf(Entity attacker) {
		if (attacker == null) return null;
		Ctx c = CTX.get(attacker.getUUID());
		if (c == null || attacker.level().getGameTime() - c.tick > 1) return null;
		return c;
	}

	private static Ctx ctxOf(DamageSource source) {
		return ctxOf(source.getEntity());
	}

	public static boolean isNoCopper(DamageSource source) {
		Ctx c = ctxOf(source);
		return c != null && c.mode == Mode.NO_COPPER;
	}

	/** Correzione del danno: chiamata da getAttackDamageBonus delle armi infuse. */
	public static float damageBonus(Entity target, float damage, DamageSource source) {
		Ctx c = ctxOf(source);
		if (c == null) return 0;
		if (c.mode == Mode.NO_COPPER) return 1.0F - damage;
		if (c.mode == Mode.WEAK && source.getEntity() instanceof LivingEntity le) {
			float full = (float) le.getAttributeValue(Attributes.ATTACK_DAMAGE);
			return full * 0.5F - damage;
		}
		return 0;
	}

	/** Colpo andato a segno: paga rame e carica, poi gli effetti. */
	public static void onHurt(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (!(attacker.level() instanceof ServerLevel level) || !(attacker instanceof Player player)) return;
		if (!(stack.getItem() instanceof Infused inf)) return;
		Ctx c = ctxOf(attacker);
		CTX.remove(attacker.getUUID());
		Mode mode = c == null ? Mode.NORMAL : c.mode;
		if (mode == Mode.NO_COPPER) {
			actionbar(player, Component.literal("Niente rame nell'inventario: l'arma fa solo 1 di danno.").withStyle(ChatFormatting.RED));
			return;
		}

		Copper.take(player, cost(inf.kind(), mode));
		Charge.drainHits(stack, mode == Mode.SMASH ? 10 / inf.drainPerHit() : 1);
		// in acqua la scossa si propaga a tutti i mob vicini (e a te)
		WaterShock.discharge(level, player);

		switch (inf.kind()) {
			case SWORD -> sword(level, player, target, mode);
			case AXE -> axe(level, player, target, mode);
			case MACE -> mace(level, player, target, mode);
			case SPEAR -> {
				Effects.sparks(level, Effects.chest(target), 14, 0.3);
				Effects.arc(level, Effects.chest(player), Effects.chest(target), 0.4);
				Effects.sound(level, target, ModSounds.ZAP, 0.8F, 1.0F);
			}
			case PICKAXE -> {
				Effects.sparks(level, Effects.chest(target), 8, 0.25);
				Effects.sound(level, target, ModSounds.ZAP_SMALL, 0.6F, 1.1F);
			}
		}
		pvp(attacker, target);
	}

	private static void sword(ServerLevel level, Player player, LivingEntity target, Mode mode) {
		if (mode != Mode.CHARGED) {
			Effects.sparks(level, Effects.chest(target), 8, 0.25);
			Effects.sound(level, target, ModSounds.ZAP_SMALL, 0.7F, 1.2F);
			return;
		}
		// fendente a mezzaluna, tre archi sul bersaglio, catene alle gambe e Lentezza II per 3 secondi
		Effects.crescent(level, player, 1.6);
		Sched.later(2, () -> {
			for (int i = 0; i < 3; i++) Effects.arc(level, Effects.chest(player).add(0, (i - 1) * 0.15, 0), Effects.chest(target).add(0, (i - 1) * 0.2, 0), 0.5);
			Effects.sparks(level, Effects.chest(target), 30, 0.35);
			Effects.ring(level, target.position(), 1.5);
		});
		Effects.sound(level, target, ModSounds.ZAP_HEAVY, 1.0F, 1.1F);
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), player);
		Sched.repeat(12, 5, i -> {
			if (target.isAlive()) Effects.chains(level, target, i);
		});
	}

	private static void axe(ServerLevel level, Player player, LivingEntity target, Mode mode) {
		if (mode == Mode.WEAK) {
			Effects.spark(level, Effects.chest(target));
			Effects.sound(level, target, ModSounds.ZAP_SMALL, 0.4F, 1.6F);
			return;
		}
		if (mode == Mode.NORMAL) {
			Effects.sparks(level, Effects.chest(target), 10, 0.25);
			Effects.sound(level, target, ModSounds.ZAP, 0.7F, 1.2F);
			return;
		}
		// scarica e contraccolpo di 3 blocchi, anche sui mob pesanti (ignora la resistenza al contraccolpo)
		Effects.sparks(level, Effects.chest(target), 36, 0.45);
		Effects.arc(level, Effects.chest(player), Effects.chest(target), 0.5);
		Effects.sound(level, target, ModSounds.ZAP_HEAVY, 1.0F, 0.9F);
		Vec3 d = target.position().subtract(player.position()).multiply(1, 0, 1);
		if (d.lengthSqr() < 1e-4) d = player.getLookAngle().multiply(1, 0, 1);
		final Vec3 dir = d.normalize();
		Sched.later(1, () -> {
			if (!target.isAlive()) return;
			target.setDeltaMovement(dir.x * 1.15, 0.38, dir.z * 1.15);
			target.hurtMarked = true;
		});
		Sched.repeat(4, 2, i -> {
			if (target.isAlive()) Effects.sparks(level, Effects.chest(target), 6, 0.3);
		});
	}

	private static void mace(ServerLevel level, Player player, LivingEntity target, Mode mode) {
		if (mode != Mode.SMASH) {
			// crepa elettrica che sfrigola per un po'
			Effects.crack(level, target);
			Effects.sound(level, target, ModSounds.CRACK, 0.9F, 1.0F);
			Sched.repeat(6, 5, i -> {
				if (target.isAlive()) Effects.sparks(level, Effects.chest(target), 3, 0.25);
			});
			return;
		}
		fall(player).landed = 0;
		// 4 fulmini veri di Minecraft in rapida sequenza sul bersaglio, 12 danni in tutto.
		// Il fulmine non incendia e non trasforma i mob: il danno lo dà la mod.
		float each = 12.0F / 4.0F;
		// i fulmini cadono comunque: se il colpo dall'alto ha già ucciso il mob, scendono dove si trovava
		Effects.crack(level, target);
		final Vec3[] spot = { target.position() };
		// scena: la telecamera esce di tre quarti mentre schiacci il martello e cadono i fulmini, uno dopo l'altro
		if (player instanceof net.minecraft.server.level.ServerPlayer sp) Cinematic.start(sp, spot[0]);
		Sched.later(Cinematic.FIRST_STRIKE, () -> {
			if (target.isAlive()) spot[0] = target.position();
			Effects.maceStrike(level, spot[0]);
			vanillaBolt(level, player, spot[0]);
			if (target.isAlive()) {
				target.invulnerableTime = 0;
				target.hurtServer(level, level.damageSources().playerAttack(player), each);
			}
			// altri 3 fulmini, uno ogni STRIKE_EVERY tick (4 in tutto)
			for (int n = 1; n <= 3; n++) {
				int nn = n;
				Sched.later(n * Cinematic.STRIKE_EVERY, () -> {
				if (target.isAlive()) spot[0] = target.position();
				Effects.maceStrike(level, spot[0]);
				// 3 fulmini veri di Minecraft in tutto: al 1°, 2° e 4° colpo
				if (nn != 2) vanillaBolt(level, player, spot[0]);
				if (!target.isAlive()) return;
				Effects.sparks(level, Effects.chest(target), 16, 0.4);
				target.invulnerableTime = 0;
				target.hurtServer(level, level.damageSources().playerAttack(player), each);
				});
			}
		});
	}

	/**
	 * Fulmine vero di Minecraft (solo effetto, niente fuoco o danno extra) un po' oltre il mob, dalla parte opposta al giocatore:
	 * la sua colonna di luce non passa sopra il giocatore.
	 */
	private static void vanillaBolt(ServerLevel level, LivingEntity player, Vec3 at) {
		Vec3 away = at.subtract(player.position()).multiply(1, 0, 1);
		away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();
		RandomSource r = level.getRandom();
		Vec3 side = new Vec3(-away.z, 0, away.x).scale((r.nextDouble() - 0.5) * 1.6);
		Effects.realLightning(level, at.add(away.scale(1.6)).add(side), (net.minecraft.world.entity.player.Player) player);
	}

	private static void pvp(LivingEntity attacker, LivingEntity target) {
		if (target instanceof ServerPlayer sp && sp != attacker) {
			PacketDistributor.sendToPlayer(sp, new ShockPayload(28));
		}
	}

	public static void emptyFeedback(ServerLevel level, Player player) {
		actionbar(player, Component.literal("Carica a zero: l'arma è spenta. Ricaricala nella bobina di Tesla.").withStyle(ChatFormatting.RED));
		Effects.sound(level, player, ModSounds.EMPTY, 0.6F, 1.0F);
	}

	public static void actionbar(Player player, Component text) {
		player.sendOverlayMessage(text);
	}
}
