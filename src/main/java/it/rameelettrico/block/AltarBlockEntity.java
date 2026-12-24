package it.rameelettrico.block;

import com.mojang.math.Transformation;
import it.rameelettrico.ModSounds;
import it.rameelettrico.item.ModItems;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Effects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Altare ossidato. Griglia 3×3: in alto 3 blocchi di rame ossidato, al centro l'arma vanilla, negli altri
 * 5 posti blocchi di rame. Con 12 livelli di esperienza un clic sul risultato avvia l'animazione (5 secondi):
 * alla fine al centro c'è l'arma infusa, carica al massimo.
 */
public class AltarBlockEntity extends BlockEntity implements MenuProvider {
	public static final int DURATION = 100;
	public static final int LEVELS = 12;
	public static final int CENTER = 4;

	private final SimpleContainer inv = new SimpleContainer(9) {
		@Override
		public void setChanged() {
			super.setChanged();
			AltarBlockEntity.this.setChanged();
		}
	};
	private int progress;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int i) {
			return i == 0 ? progress : DURATION;
		}

		@Override
		public void set(int i, int v) {
			if (i == 0) progress = v;
		}

		@Override
		public int getCount() {
			return 2;
		}
	};

	public AltarBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.ALTAR_BE, pos, state);
	}

	public static boolean isTopBlock(ItemStack s) {
		return s.is(Items.COPPER_BLOCK.weathering().oxidized()) || s.is(Items.COPPER_BLOCK.waxed().oxidized());
	}

	public static boolean isSideBlock(ItemStack s) {
		return s.is(Items.COPPER_BLOCK.weathering().unaffected()) || s.is(Items.COPPER_BLOCK.waxed().unaffected());
	}

	public static boolean isWeapon(ItemStack s) {
		return ModItems.INFUSION.containsKey(s.getItem());
	}

	/** La griglia contiene la ricetta completa: arma al centro, 3 blocchi ossidati in alto, 5 blocchi di rame attorno. */
	public static boolean recipeComplete(Container c) {
		for (int i = 0; i < 9; i++) {
			ItemStack s = c.getItem(i);
			boolean ok = i == CENTER ? isWeapon(s) : i < 3 ? isTopBlock(s) : isSideBlock(s);
			if (!ok) return false;
		}
		return true;
	}

	public static boolean enoughLevels(Player player) {
		return player.hasInfiniteMaterials() || player.experienceLevel >= LEVELS;
	}

	/** L'arma infusa, carica al massimo, che esce da un'arma normale (tiene incantesimi, nome e usura). */
	public static ItemStack infuse(ItemStack weapon) {
		Item target = ModItems.INFUSION.get(weapon.getItem());
		if (target == null) return ItemStack.EMPTY;
		ItemStack infused = weapon.transmuteCopy(target, 1);
		Charge.set(infused, Charge.max(infused));
		return infused;
	}

	public void tryStart(Player player) {
		if (progress > 0 || !(level instanceof ServerLevel sl)) return;
		if (!recipeComplete(inv) || !enoughLevels(player)) {
			Effects.sound(sl, Vec3.atCenterOf(worldPosition), ModSounds.EMPTY, 0.6F, 1.0F);
			return;
		}
		if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-LEVELS);
		for (int i = 0; i < 9; i++) if (i != CENTER) inv.getItem(i).shrink(1);
		inv.setChanged();
		progress = 1;
		Effects.sound(sl, Vec3.atCenterOf(worldPosition), ModSounds.INFUSE_START, 1.0F, 1.0F);
		setChanged();
	}

	// ---------- arma e blocchi che volteggiano sopra l'altare ----------
	private static final String TAG_WEAPON = "rame_elettrico_altar";
	/** Diverso per ogni altare: due altari vicini non si cancellano i blocchi a vicenda. */
	private final String tagOrb = "rame_elettrico_altar_orb_" + worldPosition.asLong();
	private Display.@Nullable ItemDisplay weaponDisplay;
	private final List<Display.ItemDisplay> orbs = new ArrayList<>();
	private float spin;

	private List<Display.ItemDisplay> find(ServerLevel sl, String tag, double reach) {
		return sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(worldPosition.above()).inflate(reach, 2, reach), e -> e.entityTags().contains(tag));
	}

	private Display.ItemDisplay spawn(ServerLevel sl, String tag, ItemStack stack, Vec3 at, float scale) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
		d.snapTo(at.x, at.y, at.z);
		d.addTag(tag);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
		d.setItemStack(stack);
		sl.addFreshEntity(d);
		return d;
	}

	private void clearOrbs(ServerLevel sl) {
		for (Display.ItemDisplay d : orbs) d.discard();
		orbs.clear();
		for (Display.ItemDisplay d : find(sl, tagOrb, 2.5)) d.discard();
	}

	private void tickDisplays(ServerLevel sl) {
		ItemStack w = inv.getItem(CENTER);
		if (weaponDisplay != null && weaponDisplay.isRemoved()) weaponDisplay = null;
		if (weaponDisplay == null && sl.getGameTime() % 20 == 0) {
			List<Display.ItemDisplay> f = find(sl, TAG_WEAPON, 0);
			if (!f.isEmpty()) weaponDisplay = f.get(0);
			for (int i = 1; i < f.size(); i++) f.get(i).discard();
		}
		if (w.isEmpty()) {
			if (weaponDisplay != null) weaponDisplay.discard();
			weaponDisplay = null;
			return;
		}
		Vec3 base = Vec3.atBottomCenterOf(worldPosition);
		if (weaponDisplay == null) weaponDisplay = spawn(sl, TAG_WEAPON, w.copy(), base.add(0, 1.4, 0), 0.6F);
		if (!ItemStack.isSameItemSameComponents(weaponDisplay.getItemStack(), w)) weaponDisplay.setItemStack(w.copy());
		float k = progress > 0 ? progress / (float) DURATION : 0;
		// a riposo gira piano; durante l'infusione sale e gira sempre più veloce
		spin = (spin + (progress > 0 ? 3F + 45F * k * k : 2F)) % 360F;
		double lift = progress > 0 ? 0.6 * Math.min(1, k * 3) : 0;
		double bob = Math.sin(sl.getGameTime() * 0.1) * 0.06;
		weaponDisplay.setPos(base.x, base.y + 1.4 + lift + bob, base.z);
		weaponDisplay.setYRot(spin);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, AltarBlockEntity be) {
		if (level.getGameTime() % 20 == 0) MachineTopBlock.ensure(level, pos);
		if (!(level instanceof ServerLevel sl)) return;
		be.tickDisplays(sl);
		if (be.progress <= 0) return;
		int t = be.progress++;
		float k = t / (float) DURATION;
		Vec3 top = Vec3.atBottomCenterOf(pos).add(0, 1.4 + 0.6 * Math.min(1, k * 3), 0);

		// gli 8 blocchi (veri, in miniatura) girano attorno all'arma, si stringono e ci si fondono dentro
		if (be.orbs.isEmpty()) {
			be.clearOrbs(sl); // quelli rimasti se il mondo è stato chiuso a metà infusione
			for (int i = 0; i < 8; i++) be.orbs.add(be.spawn(sl, be.tagOrb, new ItemStack(i < 3 ? Items.COPPER_BLOCK.weathering().oxidized() : Items.COPPER_BLOCK.weathering().unaffected()), top, 0.35F));
		}
		double radius = 1.6 * (1 - k) + 0.1;
		for (int i = 0; i < be.orbs.size(); i++) {
			double a = t * (0.1 + k * 0.3) + i * Math.PI / 4;
			Vec3 p = top.add(Math.cos(a) * radius, Math.sin(a * 2 + t * 0.1) * 0.35 * (1 - k), Math.sin(a) * radius);
			Display.ItemDisplay d = be.orbs.get(i);
			d.setPos(p.x, p.y, p.z);
			d.setYRot((float) (t * 9 + i * 45));
			float sc = 0.35F * (1 - k * 0.85F);
			d.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateX(t * 0.15F), new Vector3f(sc, sc, sc), new Quaternionf()));
			if (t % 4 == i % 4) Effects.bolt(sl, p, top, 0.04F + k * 0.05F, i < 3 ? 0x4FE0C0 : 0xFFA060, 4, 0.8F, 0, 1);
			if (t % 3 == 0) Effects.flash(sl, p, 0.25F, i < 3 ? 0x4FE0C0 : 0xFF9A5A, 3);
		}
		// rune che si accendono una alla volta e fulmini dai quattro parafulmini all'arma
		be.setRunes(sl, Math.min(5, 1 + (int) (k * 5)));
		Vec3 b0 = Vec3.atBottomCenterOf(pos);
		for (int c = 0; c < 4; c++) {
			Vec3 tip = b0.add((c % 2 == 0 ? -1 : 1) * 0.4375, 1.33, (c < 2 ? -1 : 1) * 0.4375);
			if (sl.getRandom().nextFloat() < 0.06F + k * 0.25F) {
				Effects.bolt(sl, tip, top, 0.03F + k * 0.05F, Effects.RGB_CYAN, 3, 0.9F, k > 0.5F ? 1 : 0);
				Effects.flash(sl, tip, 0.25F + k * 0.2F, Effects.RGB_CYAN, 3);
			}
		}
		if (t % 4 == 0) Effects.flash(sl, b0.add(0, 0.86, 0), 0.4F + k * 0.5F, Effects.RGB_CYAN, 5);
		// "orbite" di esperienza che salgono verso l'altare
		if (t % 3 == 0) Effects.flash(sl, top, 0.4F + k * 1.0F, Effects.RGB_CYAN, 4);
		if (t % 25 == 0) Effects.wave(sl, Vec3.atBottomCenterOf(pos), 1.6F + k, Effects.RGB_CYAN, 12);
		if (t > 60 && t % 6 == 0) Effects.arc(sl, top.add(0, 0.4, 0), top.add((sl.getRandom().nextDouble() - 0.5) * 2.4, 0.9, (sl.getRandom().nextDouble() - 0.5) * 2.4), 0.4);
		if (t % 20 == 0) Effects.sound(sl, top, ModSounds.INFUSE_LOOP, 0.7F, 0.8F + k * 0.8F);

		if (be.progress > DURATION) {
			be.progress = 0;
			be.clearOrbs(sl);
			be.setRunes(sl, 0);
			ItemStack infused = infuse(be.inv.getItem(CENTER));
			if (!infused.isEmpty()) be.inv.setItem(CENTER, infused);
			// lampo, fulmine finto sull'altare e anello di energia
			Effects.visualLightning(sl, Vec3.atBottomCenterOf(pos.above()));
			Effects.sparks(sl, top, 12, 0.5);
			Effects.ring(sl, Vec3.atBottomCenterOf(pos), 2.5);
			Effects.sound(sl, top, ModSounds.INFUSE_DONE, 1.0F, 1.0F);
			be.setChanged();
		}
	}

	private void setRunes(ServerLevel sl, int n) {
		BlockState st = getBlockState();
		if (st.hasProperty(AltarBlock.RUNES) && st.getValue(AltarBlock.RUNES) != n) sl.setBlock(worldPosition, st.setValue(AltarBlock.RUNES, n), 3);
	}

	public SimpleContainer inventory() {
		return inv;
	}

	public boolean busy() {
		return progress > 0;
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("container.rame_elettrico.oxidized_altar");
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
		return new AltarMenu(id, playerInv, inv, data, this);
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
		for (int i = 0; i < 9; i++) items.set(i, inv.getItem(i));
		ContainerHelper.saveAllItems(out, items);
		out.putInt("progress", progress);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(in, items);
		for (int i = 0; i < 9; i++) inv.setItem(i, items.get(i));
		progress = in.getIntOr("progress", 0);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel sl) {
			clearOrbs(sl);
			if (weaponDisplay != null) weaponDisplay.discard();
			for (Display.ItemDisplay d : find(sl, TAG_WEAPON, 0)) d.discard();
		}
		if (level != null) Containers.dropContents(level, pos, inv);
	}
}
