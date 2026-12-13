package it.rameelettrico.item;

import it.rameelettrico.logic.HitLogic;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Spada infusa (e base comune per le armi infuse che non estendono una classe vanilla). */
public class InfusedWeaponItem extends Item implements Infused {
	private final Kind kind;
	private final boolean gold;

	public InfusedWeaponItem(Kind kind, boolean gold, Properties properties) {
		super(properties);
		this.kind = kind;
		this.gold = gold;
	}

	@Override
	public Kind kind() {
		return kind;
	}

	@Override
	public boolean gold() {
		return gold;
	}

	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		return HitLogic.damageBonus(target, damage, source);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		HitLogic.onHurt(stack, target, attacker);
	}
}
