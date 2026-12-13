package it.rameelettrico.logic;

import it.rameelettrico.ModComponents;
import it.rameelettrico.item.Infused;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * Carica delle armi infuse. Oltre al valore salva anche la frazione in custom_model_data,
 * che i modelli usano per scegliere la texture (aura, vena che si spegne, scarica).
 */
public final class Charge {
	private Charge() {}

	public static boolean isInfused(ItemStack stack) {
		return stack.getItem() instanceof Infused;
	}

	public static int max(ItemStack stack) {
		return stack.getItem() instanceof Infused inf ? inf.maxCharge() : 0;
	}

	public static float get(ItemStack stack) {
		if (!isInfused(stack)) return 0;
		Float v = stack.get(ModComponents.CHARGE);
		return v == null ? max(stack) : v;
	}

	public static float fraction(ItemStack stack) {
		int m = max(stack);
		return m <= 0 ? 0 : Math.max(0, Math.min(1, get(stack) / m));
	}

	public static void set(ItemStack stack, float value) {
		int m = max(stack);
		float v = Math.max(0, Math.min(m, value));
		stack.set(ModComponents.CHARGE, v);
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(m <= 0 ? 0F : v / m), List.of(), List.of(), List.of()));
	}

	/** Toglie cariche "da colpo": moltiplica per 1,7 se l'arma è d'oro. */
	public static void drainHits(ItemStack stack, float hits) {
		if (stack.getItem() instanceof Infused inf) set(stack, get(stack) - hits * inf.drainPerHit());
	}

	public static void add(ItemStack stack, float amount) {
		set(stack, get(stack) + amount);
	}

	/** Carica mostrata al giocatore: arrotondata per eccesso, come nell'anteprima (780 - 1,7 = 779). */
	public static int shown(ItemStack stack) {
		return (int) Math.ceil(get(stack) - 1e-4);
	}
}
