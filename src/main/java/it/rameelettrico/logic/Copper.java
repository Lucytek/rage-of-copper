package it.rameelettrico.logic;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lingotti di rame nell'inventario del giocatore. In creativa sono infiniti. */
public final class Copper {
	private Copper() {}

	public static int count(Player player) {
		if (player.hasInfiniteMaterials()) return 999;
		Inventory inv = player.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.COPPER_INGOT)) n += s.getCount();
		}
		return n;
	}

	/** Toglie fino a {@code amount} lingotti; restituisce quanti ne ha tolti davvero. */
	public static int take(Player player, int amount) {
		if (player.hasInfiniteMaterials()) return amount;
		Inventory inv = player.getInventory();
		int left = amount;
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.COPPER_INGOT)) {
				int t = Math.min(left, s.getCount());
				s.shrink(t);
				left -= t;
			}
		}
		if (left != amount) inv.setChanged();
		return amount - left;
	}
}
