package it.rameelettrico.item;

import it.rameelettrico.logic.HitLogic;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;

/** Martello (mazza) infuso: tiene il colpo schiacciante vanilla e ci aggiunge crepe e fulmini. */
public class InfusedMaceItem extends MaceItem implements Infused {
	public InfusedMaceItem(Properties properties) {
		super(properties);
	}

	@Override
	public Kind kind() {
		return Kind.MACE;
	}

	@Override
	public boolean gold() {
		return false;
	}

	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		if (HitLogic.isNoCopper(source)) return HitLogic.damageBonus(target, damage, source);
		return super.getAttackDamageBonus(target, damage, source);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		HitLogic.onHurt(stack, target, attacker);
	}
}
