package it.rameelettrico.block;

import com.mojang.math.Transformation;
import it.rameelettrico.ModSounds;
import it.rameelettrico.item.Infused;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Effects;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Bobina di Tesla, come nell'anteprima: l'arma galleggia tra i due perni. Si mette un blocco di rame:
 * cade sul piano, si consuma pian piano mentre gli anelli dei perni si accendono dal basso e i fulmini
 * saltano dalle cime all'arma; quando sono tutti accesi, scoppio finale con fulmine dal cielo.
 */
public class TeslaCoilBlockEntity extends BlockEntity {
	public static final int DURATION = 200;
	public static final int BURN_DURATION = 60;
	private static final int DROP = 16;    // il blocco cade sul piano
	private static final int BURST = 160;  // tutti gli anelli accesi: scoppio
	private static final String TAG = "rame_elettrico_tesla";
	private static final String TAG_BLOCK = "rame_elettrico_tesla_block";

	private static final Map<Item, Float> LEVELS = Map.of(
		Items.COPPER_BLOCK, 0F, Items.WAXED_COPPER_BLOCK, 0F,
		Items.EXPOSED_COPPER, 0.30F, Items.WAXED_EXPOSED_COPPER, 0.30F,
		Items.WEATHERED_COPPER, 0.75F, Items.WAXED_WEATHERED_COPPER, 0.75F,
		Items.OXIDIZED_COPPER, 1.0F, Items.WAXED_OXIDIZED_COPPER, 1.0F);

	private ItemStack weapon = ItemStack.EMPTY;
	private ItemStack fuel = ItemStack.EMPTY;
	private int t;
	private int duration;
	private float from, to;
	private boolean burn;
	private float spin;
	private @Nullable Display.ItemDisplay display;
	private @Nullable Display.ItemDisplay block;

	public TeslaCoilBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.TESLA_BE, pos, state);
	}

	/** Frazione di carica data da un blocco di rame, -1 se non è un blocco di rame valido. */
	public static float copperLevel(ItemStack s) {
		Float v = LEVELS.get(s.getItem());
		return v == null ? -1 : v;
	}

	private Vec3 base() {
		return Vec3.atBottomCenterOf(worldPosition);
	}

	private Vec3 platform() {
		return base().add(0, 0.25, 0);
	}

	/** Cima dei due perni (il disco di rame). */
	private Vec3 pinTop(int side) {
		return base().add(side * 0.40625, 1.6, 0);
	}

	/** Anello i (0-8) del perno. */
	private Vec3 ring(int side, int i) {
		return base().add(side * 0.40625, (6.5 + 2 * i) / 16.0, 0);
	}

	private float progress() {
		if (t <= 0 || burn) return 0;
		return Math.max(0, Math.min(1, (t - DROP) / (float) (BURST - DROP)));
	}

	private Vec3 weaponPos() {
		double lift = t > 0 && !burn && t < BURST + 10 ? progress() * 0.25 : 0;
		return base().add(0, 0.95 + lift, 0);
	}

	public void useWith(Player player, ItemStack stack) {
		if (!(level instanceof ServerLevel sl)) return;
		if (stack.getItem() instanceof Infused) {
			if (!weapon.isEmpty()) {
				msg(player, "C'è già un'arma sulla bobina: riprendila a mano vuota.", ChatFormatting.GRAY);
				return;
			}
			weapon = stack.split(1);
			Effects.sound(sl, weaponPos(), ModSounds.ZAP_SMALL, 0.8F, 1.2F);
			for (int s = -1; s <= 1; s += 2) Effects.bolt(sl, pinTop(s), weaponPos(), 0.04F, Effects.RGB_CYAN, 4, 0.8F, 0, 1);
			syncDisplay(sl);
			setChanged();
			return;
		}
		float lv = copperLevel(stack);
		if (lv < 0) return;
		if (weapon.isEmpty()) {
			msg(player, "Metti prima un'arma infusa sulla bobina.", ChatFormatting.GRAY);
			return;
		}
		if (t > 0) {
			msg(player, "La bobina sta già lavorando.", ChatFormatting.GRAY);
			return;
		}
		if (Charge.fraction(weapon) >= 1F) {
			msg(player, "L'arma è già carica al massimo.", ChatFormatting.AQUA);
			return;
		}
		fuel = stack.copyWithCount(1);
		if (!player.hasInfiniteMaterials()) stack.shrink(1);
		t = 1;
		burn = lv <= 0;
		duration = burn ? BURN_DURATION : DURATION;
		from = Charge.get(weapon);
		to = Math.min(Charge.max(weapon), from + lv * Charge.max(weapon));
		spawnBlock(sl);
		if (burn) msg(player, "Il rame nuovo brucia e basta: serve rame che ha preso la patina.", ChatFormatting.GOLD);
		setChanged();
	}

	public void takeWeapon(Player player) {
		if (!(level instanceof ServerLevel sl) || weapon.isEmpty()) return;
		if (t > 0) {
			msg(player, "Aspetta che finisca la ricarica.", ChatFormatting.GRAY);
			return;
		}
		ItemStack w = weapon;
		weapon = ItemStack.EMPTY;
		if (!player.getInventory().add(w)) Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, w);
		removeDisplay(sl);
		Effects.sound(sl, weaponPos(), ModSounds.ZAP_SMALL, 0.5F, 0.8F);
		setChanged();
	}

	private static void msg(Player p, String s, ChatFormatting c) {
		p.displayClientMessage(Component.literal(s).withStyle(c), true);
	}

	private void setRings(ServerLevel sl, int n) {
		BlockState st = getBlockState();
		if (st.hasProperty(TeslaCoilBlock.RINGS) && st.getValue(TeslaCoilBlock.RINGS) != n) sl.setBlock(worldPosition, st.setValue(TeslaCoilBlock.RINGS, n), 3);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, TeslaCoilBlockEntity be) {
		if (level.getGameTime() % 20 == 0) MachineTopBlock.ensure(level, pos);
		if (!(level instanceof ServerLevel sl)) return;
		be.tickDisplay(sl);
		if (be.t <= 0) {
			// a riposo: qualche scintilla tra le cime dei perni
			if (!be.weapon.isEmpty() && sl.getRandom().nextInt(50) == 0)
				Effects.bolt(sl, be.pinTop(-1), be.pinTop(1), 0.025F, Effects.RGB_CYAN, 3, 1F, 0);
			return;
		}
		int t = be.t++;
		if (be.burn) be.tickBurn(sl, t);
		else be.tickCharge(sl, t);
		if (be.t > be.duration) be.finish(sl);
	}

	// ---------- blocco di rame che cade sul piano e si consuma ----------

	private void spawnBlock(ServerLevel sl) {
		removeBlock(sl);
		Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
		if (d == null) return;
		Vec3 p = platform().add(0, 2.5, 0);
		d.snapTo(p.x, p.y, p.z);
		d.addTag(TAG_BLOCK);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(BLOCK_SIZE, BLOCK_SIZE, BLOCK_SIZE), new Quaternionf()));
		d.setItemStack(fuel.isEmpty() ? new ItemStack(Items.OXIDIZED_COPPER) : fuel.copy());
		sl.addFreshEntity(d);
		block = d;
	}

	/** Pezzo del blocco: 27 frammenti che insieme formano il blocco, più schegge piccole che volano all'arma. */
	private static final class Frag {
		Display.ItemDisplay e;
		Vec3 home;
		Vec3 from;
		int start = -1;
		int life;
		float size;
		float spin;
		Frag(Display.ItemDisplay e, Vec3 home, float size, float spin) { this.e = e; this.home = home; this.size = size; this.spin = spin; }
	}

	private static final int GRID = 3;
	private static final float BLOCK_SIZE = 0.4F;
	private final List<Frag> frags = new java.util.ArrayList<>();
	private final List<Frag> chips = new java.util.ArrayList<>();
	private int detached;

	private Display.ItemDisplay piece(ServerLevel sl, Vec3 at, float size) {
		Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
		if (d == null) return null;
		d.snapTo(at.x, at.y, at.z);
		d.addTag(TAG_BLOCK);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(1);
		d.setTransformationInterpolationDuration(1);
		d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
		d.setItemStack(fuel.isEmpty() ? new ItemStack(Items.OXIDIZED_COPPER) : fuel.copy());
		sl.addFreshEntity(d);
		return d;
	}

	/** Il blocco intero, appena caduto, diventa 27 frammenti allineati che sembrano ancora un blocco solo. */
	private void shatter(ServerLevel sl) {
		if (block != null) block.discard();
		block = null;
		frags.clear();
		RandomSource r = sl.getRandom();
		float s = BLOCK_SIZE / GRID;
		Vec3 base = platform();
		List<Frag> order = new java.util.ArrayList<>();
		for (int y = GRID - 1; y >= 0; y--) {
			List<Frag> layer = new java.util.ArrayList<>();
			for (int x = 0; x < GRID; x++) for (int z = 0; z < GRID; z++) {
				Vec3 home = base.add((x - (GRID - 1) / 2.0) * s, s * 0.5 + y * s, (z - (GRID - 1) / 2.0) * s);
				Display.ItemDisplay d = piece(sl, home, s);
				if (d != null) layer.add(new Frag(d, home, s, (r.nextFloat() - 0.5F) * 0.8F));
			}
			java.util.Collections.shuffle(layer, new java.util.Random(r.nextLong()));
			order.addAll(layer);
		}
		frags.addAll(order);
		detached = 0;
	}

	private static Vec3 arc(Vec3 a, Vec3 b, double u, double lift) {
		Vec3 mid = a.add(b).scale(0.5).add(0, lift, 0);
		double v = 1 - u;
		return a.scale(v * v).add(mid.scale(2 * v * u)).add(b.scale(u * u));
	}

	/** Muove un pezzo in volo verso l'arma: si rimpicciolisce, gira e all'arrivo sparisce in un lampo. */
	private boolean fly(ServerLevel sl, Frag f, int t, Vec3 w, double lift) {
		double u = Math.min(1, (t - f.start) / (double) f.life);
		double e = u * u * (3 - 2 * u);
		Vec3 p = arc(f.from, w, e, lift);
		f.e.setPos(p.x, p.y, p.z);
		float sc = (float) (f.size * (1 - 0.85 * u));
		Quaternionf rot = new Quaternionf().rotateXYZ(f.spin * (t - f.start), f.spin * 1.7F * (t - f.start), 0);
		f.e.setTransformationInterpolationDelay(0);
		f.e.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(sc, sc, sc), new Quaternionf()));
		if (u >= 1) {
			f.e.discard();
			return true;
		}
		return false;
	}

	private void tickBlock(ServerLevel sl, int t, float shrink) {
		if (t < DROP) {
			if (block == null || block.isRemoved()) return;
			float k = Math.min(1, t / (float) DROP);
			double y = 2.5 * (1 - k * k);
			block.setPos(platform().x, platform().y + 0.4 * BLOCK_SIZE + y, platform().z);
			return;
		}
		if (t == DROP) {
			// tonfo sul piano
			Effects.sound(sl, platform(), ModSounds.ZAP, 0.8F, 0.7F);
			Effects.flash(sl, platform().add(0, 0.1, 0), 0.8F, burn ? Effects.RGB_FIRE : 0x4FE0C0, 5);
			Effects.wave(sl, platform(), 1.2F, burn ? Effects.RGB_FIRE : Effects.RGB_CYAN, 8);
		}
		if (frags.isEmpty() && detached == 0) shatter(sl);
		RandomSource r = sl.getRandom();
		Vec3 w = weaponPos();
		int col = burn ? Effects.RGB_FIRE : fuelColor();
		// i frammenti si staccano dall'alto man mano che il blocco si consuma
		int want = Math.min(frags.size(), Math.round(shrink * frags.size()));
		for (int i = detached; i < want; i++) {
			Frag f = frags.get(i);
			f.start = t;
			f.from = f.home;
			f.life = 10 + r.nextInt(6);
			Effects.flash(sl, f.home, 0.18F, col, 3);
		}
		detached = Math.max(detached, want);
		for (Frag f : frags) {
			if (f.start < 0 || f.e.isRemoved()) continue;
			if (fly(sl, f, t, w, 0.35 + (f.spin + 0.4) * 0.3)) Effects.flash(sl, w, 0.3F, col, 3);
		}
		// schegge: piccoli pezzi che si staccano di continuo dai frammenti rimasti
		Frag src = null;
		for (int i = frags.size() - 1; i >= detached; i--) if (!frags.get(i).e.isRemoved()) { src = frags.get(i); break; }
		if (src != null) {
			for (int n = 0; n < 2; n++) {
				int i = detached + r.nextInt(Math.max(1, frags.size() - detached));
				Frag from = frags.get(Math.min(i, frags.size() - 1));
				Vec3 at = from.home.add((r.nextDouble() - 0.5) * from.size, (r.nextDouble() - 0.2) * from.size, (r.nextDouble() - 0.5) * from.size);
				float sz = 0.025F + r.nextFloat() * 0.025F;
				Display.ItemDisplay d = piece(sl, at, sz);
				if (d == null) continue;
				Frag c = new Frag(d, at, sz, (r.nextFloat() - 0.5F) * 1.4F);
				c.start = t;
				c.from = at;
				c.life = 7 + r.nextInt(5);
				chips.add(c);
			}
		}
		chips.removeIf(c -> c.e.isRemoved() || fly(sl, c, t, w, 0.2 + r.nextDouble() * 0.15));
	}

	private void removeBlock(ServerLevel sl) {
		if (block != null) block.discard();
		block = null;
		for (Frag f : frags) f.e.discard();
		for (Frag f : chips) f.e.discard();
		frags.clear();
		chips.clear();
		detached = 0;
		for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(worldPosition).inflate(1, 4, 1), e -> e.getTags().contains(TAG_BLOCK))) d.discard();
	}
	private int fuelColor() {
		if (fuel.is(Items.EXPOSED_COPPER) || fuel.is(Items.WAXED_EXPOSED_COPPER)) return 0xC98B6B;
		if (fuel.is(Items.WEATHERED_COPPER) || fuel.is(Items.WAXED_WEATHERED_COPPER)) return 0x6FC893;
		return 0x4FE0C0;
	}

	// ---------- ricarica ----------

	private void tickCharge(ServerLevel sl, int t) {
		RandomSource r = sl.getRandom();
		float q = progress();
		Vec3 w = weaponPos();
		tickBlock(sl, t, t < DROP ? 0 : Math.min(1, q * 1.08F));
		if (t < DROP) return;

		if (t <= BURST) {
			Charge.set(weapon, from + (to - from) * q);
			setRings(sl, Math.min(9, (int) Math.ceil(q * 9)));
		}
		if (t == BURST) {
			burst(sl);
			return;
		}
		if (t > BURST) {
			// l'arma sfrigola ancora un po'
			if (t % 4 == 0) Effects.bolt(sl, w, w.add((r.nextDouble() - 0.5) * 1.2, (r.nextDouble() - 0.5) * 1.0, (r.nextDouble() - 0.5) * 1.2), 0.035F, Effects.RGB_WHITE, 3, 1F, 0);
			if (t % 6 == 0) Effects.sparks(sl, w, 3, 0.3);
			return;
		}

		// fulmini dalle cime dei perni all'arma, sempre più fitti e spessi
		if (r.nextFloat() < 0.1F + q * 0.8F) {
			int s = r.nextBoolean() ? -1 : 1;
			Vec3 to = w.add((r.nextDouble() - 0.5) * 0.25, (r.nextDouble() - 0.5) * 0.25, (r.nextDouble() - 0.5) * 0.25);
			Effects.bolt(sl, pinTop(s), to, 0.03F + q * 0.06F, Effects.RGB_CYAN, 3, 0.9F, q > 0.5F ? 1 : 0);
			Effects.flash(sl, pinTop(s), 0.3F + q * 0.3F, Effects.RGB_CYAN, 3);
		}
		// arco tra le due cime
		if (r.nextFloat() < 0.12F + q * 0.3F) Effects.bolt(sl, pinTop(-1), pinTop(1), 0.04F, Effects.RGB_CYAN, 3, 1.1F, 0);
		// scie di energia che spiraleggiano verso l'arma
		for (int i = 0; i < 1 + (int) (q * 2.5F); i++) {
			double a = r.nextDouble() * Math.PI * 2, rad = 1.3 + r.nextDouble() * 0.5;
			Vec3 p = w.add(Math.cos(a) * rad, (r.nextDouble() - 0.4) * 0.8, Math.sin(a) * rad);
			Effects.bolt(sl, p, w, 0.015F, r.nextFloat() < 0.4F ? Effects.RGB_WHITE : Effects.RGB_CYAN, 3, 0.35F, 0, 2);
		}
		// il blocco sul piano si consuma: energia del suo colore che sale all'arma
		if (t % 2 == 0 && q < 0.95F) Effects.bolt(sl, platform().add(0, 0.15, 0), w, 0.03F, fuelColor(), 3, 0.6F, 0, 2);
		// alone sugli anelli appena accesi, sul piano e sull'arma
		int lit = Math.min(9, (int) Math.ceil(q * 9));
		if (lit > 0 && t % 4 == 0) for (int s = -1; s <= 1; s += 2) Effects.flash(sl, ring(s, lit - 1), 0.28F, Effects.RGB_CYAN, 4);
		if (t % 5 == 0) Effects.flash(sl, platform().add(0, 0.05, 0), 0.6F + q * 0.6F, Effects.RGB_CYAN, 6);
		if (t % 3 == 0) Effects.flash(sl, w, 0.4F + q * 0.9F, Effects.RGB_CYAN, 4);

		if (t % 20 == 0) Effects.sound(sl, w, ModSounds.TESLA_HUM, 0.8F, 0.6F + q * 1.2F);
		if (t % Math.max(2, (int) (10 - q * 8)) == 0) Effects.sound(sl, w, ModSounds.TESLA_ARC, 0.5F, 0.9F + r.nextFloat() * 0.5F);
	}

	/** Tutti gli anelli accesi: lampo, onde d'urto, fulmini dai perni, raggi e fulmine dal cielo. */
	private void burst(ServerLevel sl) {
		Vec3 w = weaponPos();
		removeBlock(sl);
		Charge.set(weapon, to);
		syncDisplay(sl);
		Effects.flash(sl, w, 2.6F, Effects.RGB_WHITE, 8);
		Effects.wave(sl, w, 3.0F, Effects.RGB_CYAN, 12);
		Effects.wave(sl, base().add(0, 0.05, 0), 4.5F, Effects.RGB_CYAN, 16);
		Effects.sparks(sl, w, 28, 0.6);
		for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) Effects.bolt(sl, pinTop(s), w, 0.12F, Effects.RGB_CYAN, 10, 1.0F, 2);
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			Effects.bolt(sl, w, w.add(Math.cos(a) * 2.6, (i % 2 == 0 ? 0.4 : -0.3), Math.sin(a) * 2.6), 0.06F, Effects.RGB_CYAN, 9, 1.0F, 1);
		}
		Effects.bolt(sl, w.add(0, 30, 0), w, 0.35F, Effects.RGB_WHITE, 10, 1.0F, 3, 2);
		Effects.sound(sl, w, ModSounds.TESLA_BURST, 1.0F, 1.0F);
		sl.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1.2F, 1.6F);
		for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(8))) {
			msg(p, "Ricarica completata: " + Charge.shown(weapon) + "/" + Charge.max(weapon), ChatFormatting.AQUA);
		}
	}

	private void tickBurn(ServerLevel sl, int t) {
		RandomSource r = sl.getRandom();
		float k = t < DROP ? 0 : (t - DROP) / (float) (BURN_DURATION - DROP);
		tickBlock(sl, t, t < DROP ? 0 : Math.min(1, k * 1.1F));
		if (t < DROP) return;
		if (t == DROP) Effects.sound(sl, platform(), ModSounds.BURN, 1.0F, 1.0F);
		Vec3 c = platform().add(0, 0.15, 0);
		// il rame nuovo brucia sul piano: archi arancioni, niente carica
		if (t % 2 == 0) Effects.bolt(sl, c, c.add((r.nextDouble() - 0.5) * 1.0, 0.2 + r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 1.0), 0.05F, Effects.RGB_FIRE, 4, 1F, 1, 1);
		if (t % 3 == 0) Effects.flash(sl, c, 0.6F, Effects.RGB_FIRE, 5);
		if (t % 7 == 0) Effects.bolt(sl, pinTop(r.nextBoolean() ? -1 : 1), c, 0.04F, Effects.RGB_FIRE, 3, 1F, 0);
		if (t % 15 == 0) Effects.sound(sl, c, ModSounds.BURN, 0.7F, 0.9F + r.nextFloat() * 0.3F);
	}

	private void finish(ServerLevel sl) {
		t = 0;
		setRings(sl, 0);
		removeBlock(sl);
		if (burn) Effects.sound(sl, platform(), ModSounds.BURN, 0.5F, 0.7F);
		fuel = ItemStack.EMPTY;
		syncDisplay(sl);
		setChanged();
	}

	// ---------- arma che galleggia tra i perni ----------

	private void tickDisplay(ServerLevel sl) {
		if (weapon.isEmpty()) {
			if (display != null || sl.getGameTime() % 40 == 0) removeDisplay(sl);
			return;
		}
		if (display == null || display.isRemoved()) syncDisplay(sl);
		if (display == null) return;
		// l'arma resta di fronte tra i perni e ondeggia di 25 gradi (più veloce mentre si carica): così non li tocca mai
		float speed = t > 0 && !burn && t < BURST ? 0.06F + 0.3F * progress() : 0.05F;
		spin += speed;
		display.setYRot((float) Math.sin(spin) * 25F);
		Vec3 p = weaponPos();
		double bob = Math.sin(sl.getGameTime() * 0.12) * 0.04;
		display.setPos(p.x, p.y + bob, p.z);
		if (t > 0 && t % 10 == 0) display.setItemStack(weapon.copy());
	}

	private List<Display.ItemDisplay> findDisplays(ServerLevel sl) {
		return sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(worldPosition).inflate(0.5, 1.5, 0.5), e -> e.getTags().contains(TAG));
	}

	private void syncDisplay(ServerLevel sl) {
		if (weapon.isEmpty()) {
			removeDisplay(sl);
			return;
		}
		if (display == null || display.isRemoved()) {
			List<Display.ItemDisplay> found = findDisplays(sl);
			display = found.isEmpty() ? null : found.get(0);
			for (int i = 1; i < found.size(); i++) found.get(i).discard();
		}
		if (display == null) {
			Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
			if (d == null) return;
			Vec3 p = weaponPos();
			d.snapTo(p.x, p.y, p.z);
			d.addTag(TAG);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.5F, 0.5F, 0.5F), new Quaternionf()));
			d.setPosRotInterpolationDuration(2);
			sl.addFreshEntity(d);
			display = d;
		}
		display.setItemStack(weapon.copy());
		// bobine piazzate prima: rimpicciolisci l'arma alla nuova misura
		display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.5F, 0.5F, 0.5F), new Quaternionf()));
	}

	private void removeDisplay(ServerLevel sl) {
		if (display != null) display.discard();
		display = null;
		for (Display.ItemDisplay d : findDisplays(sl)) d.discard();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel sl) {
			removeDisplay(sl);
			removeBlock(sl);
			if (!weapon.isEmpty()) Containers.dropItemStack(sl, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, weapon);
			weapon = ItemStack.EMPTY;
		}
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		if (!weapon.isEmpty()) out.store("weapon", ItemStack.CODEC, weapon);
		if (!fuel.isEmpty()) out.store("fuel", ItemStack.CODEC, fuel);
		out.putInt("t", t);
		out.putInt("duration", duration);
		out.putFloat("from", from);
		out.putFloat("to", to);
		out.putInt("burn", burn ? 1 : 0);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		weapon = in.read("weapon", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		fuel = in.read("fuel", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		t = in.getIntOr("t", 0);
		duration = in.getIntOr("duration", DURATION);
		from = in.getFloatOr("from", 0);
		to = in.getFloatOr("to", 0);
		burn = in.getIntOr("burn", 0) == 1;
	}
}
