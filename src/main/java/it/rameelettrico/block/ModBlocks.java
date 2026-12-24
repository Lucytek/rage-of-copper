package it.rameelettrico.block;

import it.rameelettrico.RameElettrico;
import it.rameelettrico.item.ModItems;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Altare ossidato (infusione) e bobina di Tesla (ricarica), più la scheda della modalità creativa. */
public final class ModBlocks {
	public static final Block ALTAR = reg("oxidized_altar", AltarBlock::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.weathering().oxidized()).strength(3.0F, 6.0F).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK)
			.lightLevel(s -> s.getValue(AltarBlock.RUNES) > 0 ? 6 + s.getValue(AltarBlock.RUNES) : 0));
	public static final Block TESLA_COIL = reg("tesla_coil", TeslaCoilBlock::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.weathering().unaffected()).strength(3.0F, 6.0F).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK)
			.lightLevel(s -> s.getValue(TeslaCoilBlock.RINGS) > 0 ? 4 + s.getValue(TeslaCoilBlock.RINGS) : 3));

	/** Parte alta invisibile delle due macchine: non ha oggetto, nessun blocco può occupare quello spazio. */
	public static final Block MACHINE_TOP = regNoItem("machine_top", MachineTopBlock::new,
		BlockBehaviour.Properties.of().strength(3.0F, 6.0F).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).sound(SoundType.COPPER));

	public static final BlockEntityType<AltarBlockEntity> ALTAR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		RameElettrico.id("oxidized_altar"), FabricBlockEntityTypeBuilder.create(AltarBlockEntity::new, ALTAR).build());
	public static final BlockEntityType<TeslaCoilBlockEntity> TESLA_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		RameElettrico.id("tesla_coil"), FabricBlockEntityTypeBuilder.create(TeslaCoilBlockEntity::new, TESLA_COIL).build());

	public static final MenuType<AltarMenu> ALTAR_MENU = Registry.register(BuiltInRegistries.MENU,
		RameElettrico.id("oxidized_altar"), new MenuType<>(AltarMenu::new, FeatureFlags.VANILLA_SET));

	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, RameElettrico.id("main"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.rame_elettrico"))
			.icon(() -> new ItemStack(ModItems.IRON_SWORD))
			.displayItems((params, out) -> {
				out.accept(ALTAR);
				out.accept(TESLA_COIL);
				for (Item i : ModItems.ALL) out.accept(i);
			})
			.build());

	private ModBlocks() {}

	public static void init() {}

	private static Block regNoItem(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, RameElettrico.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Block reg(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, RameElettrico.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
		ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, RameElettrico.id(name));
		Registry.register(BuiltInRegistries.ITEM, ikey, new BlockItem(block, new Item.Properties().setId(ikey).useBlockDescriptionPrefix()));
		return block;
	}
}
