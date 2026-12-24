package it.rameelettrico.block;

import it.rameelettrico.item.Infused;
import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Finestra dell'altare: una crafting table. Quando la ricetta è completa il risultato compare a destra;
 * un clic lo avvia e, finita l'animazione, l'arma infusa si prende dallo stesso posto.
 */
public class AltarMenu extends AbstractContainerMenu {
	/** Posizioni della crafting table del gioco, di cui la finestra usa lo sfondo. */
	private static final int GRID_X = 30, GRID_Y = 17, RESULT_X = 124, RESULT_Y = 35, INV_Y = 84;
	public static final int RESULT = 9, FIRST_PLAYER_SLOT = 10;
	private final Container container;
	private final ContainerData data;
	private final @Nullable AltarBlockEntity altar;

	/** Lato client. */
	public AltarMenu(int id, Inventory playerInv) {
		this(id, playerInv, new SimpleContainer(9), new SimpleContainerData(2), null);
	}

	public AltarMenu(int id, Inventory playerInv, Container container, ContainerData data, @Nullable AltarBlockEntity altar) {
		super(ModBlocks.ALTAR_MENU, id);
		this.container = container;
		this.data = data;
		this.altar = altar;
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				int i = r * 3 + c;
				Predicate<ItemStack> ok = i < 3 ? AltarBlockEntity::isTopBlock : i == AltarBlockEntity.CENTER ? AltarBlockEntity::isWeapon : AltarBlockEntity::isSideBlock;
				addSlot(new Slot(container, i, GRID_X + c * 18, GRID_Y + r * 18) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return !busy() && ok.test(stack);
					}

					@Override
					public boolean mayPickup(Player player) {
						return !busy() && isActive();
					}

					/** A infusione finita l'arma si vede e si prende dal risultato, non dal centro. */
					@Override
					public boolean isActive() {
						return i != AltarBlockEntity.CENTER || !finished();
					}

					@Override
					public int getMaxStackSize() {
						return i == AltarBlockEntity.CENTER ? 1 : 64;
					}
				});
			}
		}
		addSlot(new ResultSlot());
		addStandardInventorySlots(playerInv, 8, INV_Y);
		addDataSlots(data);
	}

	public boolean busy() {
		return data.get(0) > 0;
	}

	public float progress() {
		int d = data.get(1);
		return d <= 0 ? 0 : data.get(0) / (float) d;
	}

	public Container container() {
		return container;
	}

	private boolean finished() {
		return container.getItem(AltarBlockEntity.CENTER).getItem() instanceof Infused;
	}

	/** Mostra l'arma che uscirà o quella appena finita: non ha un contenuto suo, legge il centro della griglia. */
	private final class ResultSlot extends Slot {
		ResultSlot() {
			super(AltarMenu.this.container, RESULT, RESULT_X, RESULT_Y);
		}

		@Override
		public ItemStack getItem() {
			ItemStack center = container.getItem(AltarBlockEntity.CENTER);
			if (finished()) return center;
			return !busy() && AltarBlockEntity.recipeComplete(container) ? AltarBlockEntity.infuse(center) : ItemStack.EMPTY;
		}

		@Override
		public void set(ItemStack stack) {
			if (stack.isEmpty() && finished()) container.setItem(AltarBlockEntity.CENTER, ItemStack.EMPTY);
		}

		@Override
		public ItemStack remove(int amount) {
			return finished() ? container.removeItem(AltarBlockEntity.CENTER, amount) : ItemStack.EMPTY;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return finished();
		}
	}

	/** Clic sul risultato non ancora fatto: parte l'infusione. Tutto il resto è come in ogni finestra. */
	@Override
	public void clicked(int slotId, int button, ContainerInput type, Player player) {
		if (slotId == RESULT && !finished()) {
			if (altar != null && slots.get(RESULT).hasItem()) altar.tryStart(player);
			return;
		}
		super.clicked(slotId, button, type, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (busy()) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index < FIRST_PLAYER_SLOT) {
			if (!moveItemStackTo(stack, FIRST_PLAYER_SLOT, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			boolean moved = false;
			if (AltarBlockEntity.isWeapon(stack)) moved = moveItemStackTo(stack, 4, 5, false);
			else if (AltarBlockEntity.isTopBlock(stack)) moved = spread(stack, 0, 1, 2);
			else if (AltarBlockEntity.isSideBlock(stack)) moved = spread(stack, 3, 5, 6, 7, 8);
			if (!moved) return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		return copy;
	}

	/** Shift+clic: un blocco alla volta nel posto più vuoto, così una pila sola riempie tutta la fila. */
	private boolean spread(ItemStack stack, int... targets) {
		boolean moved = false;
		while (!stack.isEmpty()) {
			Slot best = null;
			for (int i : targets) {
				Slot s = slots.get(i);
				boolean fits = !s.hasItem() || ItemStack.isSameItemSameComponents(s.getItem(), stack) && s.getItem().getCount() < s.getMaxStackSize(stack);
				if (fits && s.mayPlace(stack) && (best == null || s.getItem().getCount() < best.getItem().getCount())) best = s;
			}
			if (best == null) break;
			if (best.hasItem()) best.getItem().grow(1);
			else best.set(stack.copyWithCount(1));
			best.setChanged();
			stack.shrink(1);
			moved = true;
		}
		return moved;
	}

	@Override
	public boolean stillValid(Player player) {
		return altar == null || Container.stillValidBlockEntity(altar, player);
	}
}
