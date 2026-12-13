package it.rameelettrico.item;

import it.rameelettrico.ModComponents;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Mining;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Piccone infuso: rompe tutto quello che rompe il diamante, accelera fino a +50% dopo 10 blocchi
 * (vedi {@link Mining}). Con la carica a zero è spento: scava come a mani nude.
 */
public class InfusedPickaxeItem extends InfusedWeaponItem {
	public InfusedPickaxeItem(boolean gold, Properties properties) {
		super(Kind.PICKAXE, gold, properties);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (Charge.get(stack) <= 0) return 1.0F;
		float base = super.getDestroySpeed(stack, state);
		if (base <= 1.0F) return base;
		return base * (1.0F + stack.getOrDefault(ModComponents.MINING_BOOST, 0F));
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		if (Charge.get(stack) <= 0) return !state.requiresCorrectToolForDrops();
		return super.isCorrectToolForDrops(stack, state);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		super.inventoryTick(stack, level, entity, slot);
		Mining.tickPickaxe(stack, level, entity);
	}
}
