package it.rameelettrico.item;

import it.rameelettrico.ModComponents;
import it.rameelettrico.RameElettrico;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.EitherHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.Weapon;

/**
 * Le 9 armi infuse. Danni come nell'anteprima: spada 6, ascia 9, piccone 4, lancia 5 (oro +30%), martello 6.
 * Durabilità del diamante (1561) per ferro e oro; il piccone rompe quello che rompe il diamante.
 */
public final class ModItems {
	public static final ToolMaterial INFUSED_IRON = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 6.0F, 0.0F, 14, ItemTags.IRON_TOOL_MATERIALS);
	public static final ToolMaterial INFUSED_GOLD = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 12.0F, 0.0F, 22, ItemTags.GOLD_TOOL_MATERIALS);
	private static final float GOLD = 1.3F;

	public static final Item IRON_SWORD = reg("infused_iron_sword", p -> new InfusedWeaponItem(Infused.Kind.SWORD, false, p), charged(780).sword(INFUSED_IRON, 6 - 1, -2.4F));
	public static final Item GOLDEN_SWORD = reg("infused_golden_sword", p -> new InfusedWeaponItem(Infused.Kind.SWORD, true, p), charged(780).sword(INFUSED_GOLD, 6 * GOLD - 1, -2.4F));
	public static final Item IRON_AXE = reg("infused_iron_axe", p -> new InfusedAxeItem(INFUSED_IRON, 9 - 1, -3.1F, false, p), charged(780));
	public static final Item GOLDEN_AXE = reg("infused_golden_axe", p -> new InfusedAxeItem(INFUSED_GOLD, 9 * GOLD - 1, -3.0F, true, p), charged(780));
	public static final Item IRON_PICKAXE = reg("infused_iron_pickaxe", p -> new InfusedPickaxeItem(false, p), charged(780).pickaxe(INFUSED_IRON, 4 - 1, -2.8F));
	public static final Item GOLDEN_PICKAXE = reg("infused_golden_pickaxe", p -> new InfusedPickaxeItem(true, p), charged(780).pickaxe(INFUSED_GOLD, 4 * GOLD - 1, -2.8F));
	public static final Item IRON_SPEAR = reg("infused_iron_spear", p -> new InfusedSpearItem(false, p), spear(charged(780), INFUSED_IRON, 5 - 1));
	public static final Item GOLDEN_SPEAR = reg("infused_golden_spear", p -> new InfusedSpearItem(true, p), spear(charged(780), INFUSED_GOLD, 5 * GOLD - 1));
	public static final Item MACE = reg("infused_mace", InfusedMaceItem::new, charged(250)
		.rarity(Rarity.EPIC)
		.durability(500)
		.component(DataComponents.TOOL, MaceItem.createToolProperties())
		.repairable(Items.BREEZE_ROD)
		.attributes(MaceItem.createAttributes())
		.enchantable(15)
		.component(DataComponents.WEAPON, new Weapon(1)));

	/** Arma vanilla da mettere al centro dell'altare → arma infusa che ne esce. */
	public static final Map<Item, Item> INFUSION = new LinkedHashMap<>();

	public static final List<Item> ALL = List.of(IRON_SWORD, GOLDEN_SWORD, IRON_AXE, GOLDEN_AXE, IRON_PICKAXE, GOLDEN_PICKAXE, IRON_SPEAR, GOLDEN_SPEAR, MACE);

	static {
		INFUSION.put(Items.IRON_SWORD, IRON_SWORD);
		INFUSION.put(Items.GOLDEN_SWORD, GOLDEN_SWORD);
		INFUSION.put(Items.IRON_AXE, IRON_AXE);
		INFUSION.put(Items.GOLDEN_AXE, GOLDEN_AXE);
		INFUSION.put(Items.IRON_PICKAXE, IRON_PICKAXE);
		INFUSION.put(Items.GOLDEN_PICKAXE, GOLDEN_PICKAXE);
		INFUSION.put(Items.IRON_SPEAR, IRON_SPEAR);
		INFUSION.put(Items.GOLDEN_SPEAR, GOLDEN_SPEAR);
		INFUSION.put(Items.MACE, MACE);
	}

	private ModItems() {}

	public static void init() {}

	/** Proprietà comuni: carica piena alla nascita (e texture con l'aura). */
	private static Item.Properties charged(int max) {
		return new Item.Properties()
			.component(ModComponents.CHARGE, (float) max)
			.component(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(1.0F), List.of(), List.of(), List.of()));
	}

	/** Lancia: come quella vanilla per portata e animazione, ma il tasto destro lo gestiamo noi (attacco in carica). */
	private static Item.Properties spear(Item.Properties p, ToolMaterial m, float damageBonus) {
		float speed = 0.95F;
		return p.durability(m.durability())
			.repairable(m.repairItems())
			.enchantable(m.enchantmentValue())
			.component(DataComponents.DAMAGE_TYPE, new EitherHolder<>(DamageTypes.SPEAR))
			.component(DataComponents.ATTACK_RANGE, new AttackRange(2.0F, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F))
			.component(DataComponents.SWING_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, (int) (speed * 20.0F)))
			.attributes(ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damageBonus, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, 1.0F / speed - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.build())
			.component(DataComponents.WEAPON, new Weapon(1));
	}

	private static Item reg(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, RameElettrico.id(name));
		Item item = factory.apply(props.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
