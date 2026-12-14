package it.rameelettrico.logic;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Rame che le armi consumano. In creativa è infinito.
 * Se indossi pezzi di armatura di rame paghi con la loro durabilità invece dei lingotti (1 lingotto = 1 punto):
 * ogni punto lo toglie al pezzo più integro (in percentuale), così con più pezzi si consumano in modo pari, uno alla volta.
 * Quando l'armatura si rompe tornano a servire i lingotti.
 */
public final class Copper {
	public static final int DURABILITY_PER_INGOT = 1;
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Item[] ARMOR = {Items.COPPER_HELMET, Items.COPPER_CHESTPLATE, Items.COPPER_LEGGINGS, Items.COPPER_BOOTS};

	private Copper() {}

	private static boolean isCopperArmor(ItemStack s, int i) {
		return s.is(ARMOR[i]) && s.isDamageableItem();
	}

	private static int left(ItemStack s) {
		return s.getMaxDamage() - s.getDamageValue();
	}

	/** Lingotti "equivalenti" pagabili con l'armatura di rame indossata. */
	public static int armor(Player player) {
		int n = 0;
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack s = player.getItemBySlot(SLOTS[i]);
			if (isCopperArmor(s, i)) n += left(s) / DURABILITY_PER_INGOT;
		}
		return n;
	}

	public static int ingots(Player player) {
		Inventory inv = player.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.COPPER_INGOT)) n += s.getCount();
		}
		return n;
	}

	public static int count(Player player) {
		if (player.hasInfiniteMaterials()) return 999;
		return armor(player) + ingots(player);
	}

	/** Toglie fino a {@code amount}: prima dall'armatura di rame, poi dai lingotti. Restituisce quanto ha tolto davvero. */
	public static int take(Player player, int amount) {
		if (player.hasInfiniteMaterials()) return amount;
		int left = amount;
		while (left > 0) {
			// il pezzo con la percentuale di durabilità più alta paga il prossimo punto: così si consumano in modo pari
			int best = -1;
			float bestFrac = -1;
			for (int i = 0; i < SLOTS.length; i++) {
				ItemStack s = player.getItemBySlot(SLOTS[i]);
				if (!isCopperArmor(s, i)) continue;
				int l = left(s);
				float frac = l / (float) s.getMaxDamage();
				if (l >= DURABILITY_PER_INGOT && frac > bestFrac) { best = i; bestFrac = frac; }
			}
			if (best < 0) break;
			player.getItemBySlot(SLOTS[best]).hurtAndBreak(DURABILITY_PER_INGOT, player, SLOTS[best]);
			left--;
		}
		Inventory inv = player.getInventory();
		int fromIngots = left;
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.COPPER_INGOT)) {
				int t = Math.min(left, s.getCount());
				s.shrink(t);
				left -= t;
			}
		}
		if (left != fromIngots) inv.setChanged();
		return amount - left;
	}
}
