package it.rameelettrico.block;

import com.mojang.math.Transformation;
import it.rameelettrico.ModSounds;
import it.rameelettrico.logic.Effects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Il blocco di rame sulla bobina: cade sul piano, si sbriciola e i suoi pezzi volano verso l'arma. */
final class CoilFuelBlock {
	private static final String TAG_BLOCK = "rame_elettrico_tesla_block";
	private static final int GRID = 3;
	private static final float BLOCK_SIZE = 0.4F;

	private final TeslaCoilBlockEntity coil;
	private Display.@Nullable ItemDisplay block;
	private final List<Frag> frags = new ArrayList<>();
	private final List<Frag> chips = new ArrayList<>();
	private int detached;

	CoilFuelBlock(TeslaCoilBlockEntity coil) {
		this.coil = coil;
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
		Frag(Display.ItemDisplay e, Vec3 home, float size, float spin) {
			this.e = e;
			this.home = home;
			this.size = size;
			this.spin = spin;
		}
	}

	void spawn(ServerLevel sl) {
		remove(sl);
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
		if (d == null) return;
		Vec3 p = coil.platform().add(0, 2.5, 0);
		d.snapTo(p.x, p.y, p.z);
		d.addTag(TAG_BLOCK);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(BLOCK_SIZE, BLOCK_SIZE, BLOCK_SIZE), new Quaternionf()));
		d.setItemStack(coil.fuel.isEmpty() ? new ItemStack(Items.COPPER_BLOCK.weathering().oxidized()) : coil.fuel.copy());
		sl.addFreshEntity(d);
		block = d;
	}

	private Display.ItemDisplay piece(ServerLevel sl, Vec3 at, float size) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
		if (d == null) return null;
		d.snapTo(at.x, at.y, at.z);
		d.addTag(TAG_BLOCK);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(1);
		d.setTransformationInterpolationDuration(1);
		d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
		d.setItemStack(coil.fuel.isEmpty() ? new ItemStack(Items.COPPER_BLOCK.weathering().oxidized()) : coil.fuel.copy());
		sl.addFreshEntity(d);
		return d;
	}

	/** Il blocco intero, appena caduto, diventa 27 frammenti allineati che sembrano ancora un blocco solo. */
	private void shatter(ServerLevel sl) {
		remove(sl);
		RandomSource r = sl.getRandom();
		float s = BLOCK_SIZE / GRID;
		Vec3 base = coil.platform();
		List<Frag> order = new ArrayList<>();
		for (int y = GRID - 1; y >= 0; y--) {
			List<Frag> layer = new ArrayList<>();
			for (int x = 0; x < GRID; x++) for (int z = 0; z < GRID; z++) {
				Vec3 home = base.add((x - (GRID - 1) / 2.0) * s, s * 0.5 + y * s, (z - (GRID - 1) / 2.0) * s);
				Display.ItemDisplay d = piece(sl, home, s);
				if (d != null) layer.add(new Frag(d, home, s, (r.nextFloat() - 0.5F) * 0.8F));
			}
			Collections.shuffle(layer, new Random(r.nextLong()));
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

	void tick(ServerLevel sl, int t, float shrink) {
		if (t < TeslaCoilBlockEntity.DROP) {
			if (block == null || block.isRemoved()) return;
			float k = Math.min(1, t / (float) TeslaCoilBlockEntity.DROP);
			double y = 2.5 * (1 - k * k);
			block.setPos(coil.platform().x, coil.platform().y + 0.4 * BLOCK_SIZE + y, coil.platform().z);
			return;
		}
		if (t == TeslaCoilBlockEntity.DROP) {
			// tonfo sul piano
			Effects.sound(sl, coil.platform(), ModSounds.ZAP, 0.8F, 0.7F);
			Effects.flash(sl, coil.platform().add(0, 0.1, 0), 0.8F, coil.burn ? Effects.RGB_FIRE : 0x4FE0C0, 5);
			Effects.wave(sl, coil.platform(), 1.2F, coil.burn ? Effects.RGB_FIRE : Effects.RGB_CYAN, 8);
		}
		if (frags.isEmpty() && detached == 0) shatter(sl);
		RandomSource r = sl.getRandom();
		Vec3 w = coil.weaponPos();
		int col = coil.burn ? Effects.RGB_FIRE : color();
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

	void remove(ServerLevel sl) {
		if (block != null) block.discard();
		block = null;
		for (Frag f : frags) f.e.discard();
		for (Frag f : chips) f.e.discard();
		frags.clear();
		chips.clear();
		detached = 0;
		for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(coil.getBlockPos()).expandTowards(0, 3, 0), e -> e.entityTags().contains(TAG_BLOCK))) d.discard();
	}

	/** Colore dell'energia che sale dal blocco, secondo la sua patina. */
	int color() {
		if (coil.fuel.is(Items.COPPER_BLOCK.weathering().exposed()) || coil.fuel.is(Items.COPPER_BLOCK.waxed().exposed())) return 0xC98B6B;
		if (coil.fuel.is(Items.COPPER_BLOCK.weathering().weathered()) || coil.fuel.is(Items.COPPER_BLOCK.waxed().weathered())) return 0x6FC893;
		return 0x4FE0C0;
	}
}
