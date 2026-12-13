package it.rameelettrico.item;

import it.rameelettrico.logic.HitLogic;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;

/** Ascia infusa: resta un'ascia vera (scortecciare, togliere la cera...). */
public class InfusedAxeItem extends AxeItem implements Infused {
	private final boolean gold;

	public InfusedAxeItem(ToolMaterial material, float damage, float speed, boolean gold, Properties properties) {
		super(material, damage, speed, properties);
		this.gold = gold;
	}

	@Override
	public Kind kind() {
		return Kind.AXE;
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
