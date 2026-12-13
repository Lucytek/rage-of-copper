package it.rameelettrico.block;

import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Finestra dell'altare: griglia 3×3 + inventario. Il pulsante "Infondi" è il bottone 0. */
public class AltarMenu extends AbstractContainerMenu {
	public static final int GRID_X = 30, GRID_Y = 17, INV_Y = 126;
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
						return !busy() && (ok.test(stack) || (i == AltarBlockEntity.CENTER && stack.getItem() instanceof it.rameelettrico.item.Infused));
					}

					@Override
					public boolean mayPickup(Player player) {
						return !busy();
					}

					@Override
					public int getMaxStackSize() {
						return i == AltarBlockEntity.CENTER ? 1 : 64;
					}
				});
			}
		}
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

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id == 0 && altar != null) {
			altar.tryStart(player);
			return true;
		}
		return false;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (busy()) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index < 9) {
			if (!moveItemStackTo(stack, 9, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			boolean moved = false;
			if (AltarBlockEntity.isWeapon(stack)) moved = moveItemStackTo(stack, 4, 5, false);
			else if (AltarBlockEntity.isTopBlock(stack)) moved = moveItemStackTo(stack, 0, 3, false);
			else if (AltarBlockEntity.isSideBlock(stack)) moved = moveItemStackTo(stack, 3, 4, false) | moveItemStackTo(stack, 5, 9, false);
			if (!moved) return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		return copy;
	}

	@Override
	public boolean stillValid(Player player) {
		return altar == null || Container.stillValidBlockEntity(altar, player);
	}
}
