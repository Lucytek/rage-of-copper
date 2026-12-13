package it.rameelettrico.item;

import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.SpearLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Lancia infusa: clic sinistro = colpo normale; tasto destro tenuto premuto = attacco in carica. */
public class InfusedSpearItem extends InfusedWeaponItem {
	public InfusedSpearItem(boolean gold, Properties properties) {
		super(Kind.SPEAR, gold, properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (Charge.get(stack) <= 0) {
			if (level instanceof ServerLevel) SpearLogic.emptyFeedback(player);
			return InteractionResult.FAIL;
		}
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.TRIDENT;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
		if (level instanceof ServerLevel sl && entity instanceof Player p) {
			SpearLogic.tick(stack, sl, p, getUseDuration(stack, entity) - remaining);
		}
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
		if (level instanceof ServerLevel sl && entity instanceof Player p) {
			SpearLogic.release(stack, sl, p, getUseDuration(stack, entity) - remaining);
		}
		return true;
	}
}
