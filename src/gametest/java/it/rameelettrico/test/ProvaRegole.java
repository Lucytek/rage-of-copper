package it.rameelettrico.test;

import com.mojang.authlib.GameProfile;
import it.rameelettrico.ModComponents;
import it.rameelettrico.block.AltarBlockEntity;
import it.rameelettrico.block.AltarMenu;
import it.rameelettrico.block.ModBlocks;
import it.rameelettrico.item.ModItems;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Mining;
import it.rameelettrico.logic.WaterShock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Prove delle regole senza schermo: ricette, altare e scossa in acqua. */
public class ProvaRegole {
	private static final BlockPos ALTAR = new BlockPos(3, 1, 3);

	private static void check(GameTestHelper h, boolean ok, String what) {
		if (!ok) throw h.assertionException(net.minecraft.network.chat.Component.literal(what));
	}

	private static Item craft(GameTestHelper h, Item... grid) {
		List<ItemStack> items = new ArrayList<>();
		for (Item i : grid) items.add(new ItemStack(i));
		CraftingInput in = CraftingInput.of(3, 3, items);
		return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
			.map(r -> r.value().assemble(in).getItem()).orElse(Items.AIR);
	}

	@GameTest
	public void ricetteAlBanco(GameTestHelper h) {
		Item altar = ModBlocks.ALTAR.asItem(), coil = ModBlocks.TESLA_COIL.asItem();
		check(h, craft(h, Items.CHISELED_COPPER.weathering().oxidized(), Items.LIGHTNING_ROD.weathering().unaffected(), Items.CHISELED_COPPER.weathering().oxidized(),
			Items.COPPER_GRATE.weathering().oxidized(), Items.COPPER_BLOCK.weathering().oxidized(), Items.COPPER_GRATE.weathering().oxidized(),
			Items.CUT_COPPER.weathering().oxidized(), Items.CUT_COPPER.weathering().oxidized(), Items.CUT_COPPER.weathering().oxidized()) == altar, "altare");
		check(h, craft(h, Items.CHISELED_COPPER.waxed().oxidized(), Items.LIGHTNING_ROD.weathering().oxidized(), Items.CHISELED_COPPER.weathering().oxidized(),
			Items.COPPER_GRATE.waxed().oxidized(), Items.COPPER_BLOCK.waxed().oxidized(), Items.COPPER_GRATE.weathering().oxidized(),
			Items.CUT_COPPER.waxed().oxidized(), Items.CUT_COPPER.weathering().oxidized(), Items.CUT_COPPER.weathering().oxidized()) == altar, "altare con rame cerato");
		check(h, craft(h, Items.LIGHTNING_ROD.weathering().unaffected(), Items.COPPER_BULB.weathering().unaffected(), Items.LIGHTNING_ROD.weathering().unaffected(),
			Items.COPPER_INGOT, Items.REDSTONE_BLOCK, Items.COPPER_INGOT,
			Items.COPPER_BLOCK.weathering().unaffected(), Items.COPPER_BLOCK.weathering().unaffected(), Items.COPPER_BLOCK.weathering().unaffected()) == coil, "bobina");
		check(h, craft(h, Items.LIGHTNING_ROD.weathering().unaffected(), Items.COPPER_BULB.weathering().unaffected(), Items.LIGHTNING_ROD.weathering().unaffected(),
			Items.COPPER_INGOT, Items.REDSTONE_BLOCK, Items.COPPER_INGOT,
			Items.COPPER_BLOCK.weathering().oxidized(), Items.COPPER_BLOCK.weathering().unaffected(), Items.COPPER_BLOCK.weathering().unaffected()) == Items.AIR, "bobina con rame sbagliato");
		h.succeed();
	}

	@GameTest
	public void ricetteNelLibro(GameTestHelper h) {
		for (String n : new String[] {"oxidized_altar", "tesla_coil"})
			check(h, h.getLevel().getServer().getAdvancements().get(it.rameelettrico.RameElettrico.id("recipes/misc/" + n)) != null, "sblocco " + n);
		h.succeed();
	}

	@GameTest
	public void shiftClicRiempieLaFila(GameTestHelper h) {
		h.setBlock(ALTAR, ModBlocks.ALTAR);
		AltarBlockEntity be = h.getBlockEntity(ALTAR, AltarBlockEntity.class);
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.getInventory().setItem(0, new ItemStack(Items.COPPER_BLOCK.weathering().unaffected(), 7));
		p.getInventory().setItem(1, new ItemStack(Items.COPPER_BLOCK.waxed().oxidized(), 3));
		p.getInventory().setItem(2, new ItemStack(Items.IRON_SWORD));
		AltarMenu m = new AltarMenu(1, p.getInventory(), be.inventory(), new SimpleContainerData(2), be);
		// gli slot della barra rapida sono gli ultimi nove
		for (int i = 0; i < 3; i++) m.quickMoveStack(p, 37 + i);
		int copper = 0;
		for (int i : new int[] {3, 5, 6, 7, 8}) copper += be.inventory().getItem(i).getCount();
		check(h, copper == 7, "rame spostato: " + copper);
		p.experienceLevel = 11;
		check(h, !AltarBlockEntity.enoughLevels(p), "con 11 livelli non deve partire");
		p.experienceLevel = 12;
		check(h, AltarBlockEntity.enoughLevels(p) && AltarBlockEntity.recipeComplete(be.inventory()), "con 12 livelli deve essere pronto");
		h.succeed();
	}

	/** Il risultato non si può prendere prima dell'infusione, il clic la avvia, e alla fine esce una sola arma. */
	@GameTest(maxTicks = 200)
	public void risultatoComeCraftingTable(GameTestHelper h) {
		h.setBlock(ALTAR, ModBlocks.ALTAR);
		AltarBlockEntity be = h.getBlockEntity(ALTAR, AltarBlockEntity.class);
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		AltarMenu m = (AltarMenu) be.createMenu(1, p.getInventory(), p);
		check(h, !m.getSlot(AltarMenu.RESULT).hasItem(), "griglia vuota: nessun risultato");
		fill(be, Items.IRON_SWORD);
		check(h, m.getSlot(AltarMenu.RESULT).getItem().is(ModItems.IRON_SWORD), "il risultato deve comparire");
		m.clicked(AltarMenu.RESULT, 0, ContainerInput.PICKUP, p);
		check(h, !be.busy() && m.getCarried().isEmpty(), "senza livelli non deve partire");
		p.experienceLevel = 12;
		m.clicked(AltarMenu.RESULT, 0, ContainerInput.SWAP, p);
		check(h, be.busy() && p.getInventory().isEmpty(), "il clic deve solo avviare l'infusione");
		h.runAfterDelay(125, () -> {
			// tasto 1 sopra il risultato: è il caso in cui un'arma potrebbe duplicarsi
			m.clicked(AltarMenu.RESULT, 0, ContainerInput.SWAP, p);
			check(h, p.getInventory().getItem(0).is(ModItems.IRON_SWORD), "arma non presa");
			check(h, be.inventory().isEmpty() && !m.getSlot(AltarMenu.RESULT).hasItem(), "arma duplicata");
			be.inventory().setItem(AltarBlockEntity.CENTER, new ItemStack(ModItems.MACE));
			m.clicked(AltarMenu.RESULT, 0, ContainerInput.QUICK_MOVE, p);
			check(h, p.getInventory().countItem(ModItems.MACE) == 1 && be.inventory().isEmpty(), "Maiusc+clic");
			be.inventory().setItem(AltarBlockEntity.CENTER, new ItemStack(ModItems.MACE));
			m.clicked(AltarMenu.RESULT, 0, ContainerInput.PICKUP, p);
			check(h, m.getCarried().is(ModItems.MACE) && be.inventory().isEmpty(), "clic normale");
			h.succeed();
		});
	}

	private static void fill(AltarBlockEntity be, Item weapon) {
		for (int i = 0; i < 9; i++) be.inventory().setItem(i, new ItemStack(i < 3 ? Items.COPPER_BLOCK.weathering().oxidized() : Items.COPPER_BLOCK.weathering().unaffected()));
		be.inventory().setItem(AltarBlockEntity.CENTER, new ItemStack(weapon));
	}

	/** Le 9 infusioni su altari attaccati: ognuno consuma il suo e dà l'arma giusta, carica al massimo. */
	@GameTest(maxTicks = 200)
	public void noveInfusioni(GameTestHelper h) {
		List<Item> weapons = List.copyOf(ModItems.INFUSION.keySet());
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.experienceLevel = 12 * weapons.size();
		List<BlockPos> at = new ArrayList<>();
		for (int i = 0; i < weapons.size(); i++) {
			BlockPos pos = new BlockPos(1 + i % 3, 1, 1 + i / 3);
			at.add(pos);
			h.setBlock(pos, ModBlocks.ALTAR);
			AltarBlockEntity be = h.getBlockEntity(pos, AltarBlockEntity.class);
			fill(be, weapons.get(i));
			be.tryStart(p);
			check(h, be.busy(), "infusione non partita: " + weapons.get(i));
		}
		check(h, p.experienceLevel == 0, "livelli rimasti: " + p.experienceLevel);
		h.runAfterDelay(50, () -> check(h, displays(h) == 9 * 9, "a metà: armi e blocchi in volo " + displays(h) + " invece di 81"));
		h.runAfterDelay(125, () -> {
			for (int i = 0; i < at.size(); i++) {
				AltarBlockEntity be = h.getBlockEntity(at.get(i), AltarBlockEntity.class);
				ItemStack out = be.inventory().getItem(AltarBlockEntity.CENTER);
				check(h, out.is(ModItems.INFUSION.get(weapons.get(i))), "risultato sbagliato: " + out);
				check(h, Charge.fraction(out) == 1F, "carica non piena: " + out);
				check(h, be.inventory().getItem(0).isEmpty() && be.inventory().getItem(8).isEmpty(), "blocchi non consumati");
			}
			check(h, displays(h) == 9, "alla fine: armi esposte " + displays(h) + " invece di 9");
			h.succeed();
		});
	}

	private static int displays(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, h.getBounds().inflate(2), e -> true).size();
	}

	/** Piccone: costi e serie, drop normale sulla roccia e a volte triplo sui minerali, niente sui blocchi protetti. */
	@GameTest(maxTicks = 40)
	public void piccone(GameTestHelper h) {
		FakePlayer p = FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "prova-piccone"));
		p.setPos(h.absoluteVec(new Vec3(4, 2, 4)));
		p.getInventory().setItem(0, new ItemStack(ModItems.IRON_PICKAXE));
		p.getInventory().setItem(1, new ItemStack(Items.COPPER_INGOT, 64));
		for (int i = 0; i < 10; i++) h.setBlock(rock(i), Blocks.STONE);
		for (int i = 0; i < 40; i++) h.setBlock(ore(i), Blocks.IRON_ORE);
		h.setBlock(ALTAR.above(4), Blocks.STONE);

		BlockPos safe = h.absolutePos(ALTAR.above(4));
		// come farebbe una mod che protegge le zone
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> !pos.equals(safe));
		p.gameMode.destroyBlock(safe);
		h.assertBlockPresent(Blocks.STONE, ALTAR.above(4));

		for (int i = 0; i < 9; i++) p.gameMode.destroyBlock(h.absolutePos(rock(i)));
		h.runAfterDelay(3, () -> {
			float boost = p.getMainHandItem().getOrDefault(ModComponents.MINING_BOOST, 0F);
			check(h, Math.abs(boost - 0.45F) < 0.001F, "9 blocchi rotti e 1 protetto: velocità " + boost);
			check(h, dropped(h, Items.COBBLESTONE) == 9, "pietrisco " + dropped(h, Items.COBBLESTONE));
			check(h, p.getInventory().countItem(Items.COPPER_INGOT) == 63, "un lingotto ogni 5 blocchi");
			for (int i = 0; i < 40; i++) p.gameMode.destroyBlock(h.absolutePos(ore(i)));
		});
		h.runAfterDelay(6, () -> {
			int iron = dropped(h, Items.RAW_IRON);
			check(h, iron > 40 && iron < 120 && iron % 2 == 0, "ferro grezzo " + iron + " da 40 minerali");
			check(h, Mining.isFast(p), "modalità veloce");
			h.succeed();
		});
	}

	private static BlockPos rock(int i) {
		return new BlockPos(i % 5, 1, i / 5);
	}

	private static BlockPos ore(int i) {
		return new BlockPos(i % 8, 3, i / 8);
	}

	private static int dropped(GameTestHelper h, Item item) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(2), e -> e.getItem().is(item))
			.stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	/** I messaggi esistono in tutte e due le lingue, con gli stessi numeri dentro, e si compongono senza errori. */
	@GameTest
	public void messaggiTradotti(GameTestHelper h) {
		Map<String, String> it = language("it_it"), en = language("en_us");
		check(h, it.keySet().equals(en.keySet()), "voci diverse tra italiano e inglese");
		for (String key : en.keySet()) {
			check(h, it.get(key).split("%s", -1).length == en.get(key).split("%s", -1).length, "numeri diversi in " + key);
			String text = net.minecraft.network.chat.Component.translatable(key, 1, 2).getString();
			check(h, text.equals(en.get(key).replaceFirst("%s", "1").replaceFirst("%s", "2").replace("%%", "%")), key + " -> " + text);
		}
		h.succeed();
	}

	private static Map<String, String> language(String code) {
		Map<String, String> out = new HashMap<>();
		Language.loadFromJson(it.rameelettrico.RameElettrico.class.getResourceAsStream("/assets/rame_elettrico/lang/" + code + ".json"), out::put);
		return out;
	}

	/** In acqua la scossa toglie 1 anche a chi colpisce. */
	@GameTest
	public void scossaInAcqua(GameTestHelper h) {
		for (int x = 1; x < 6; x++) for (int z = 1; z < 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5)));
		p.baseTick();
		check(h, p.isInWater(), "il giocatore di prova non è in acqua");
		float before = p.getHealth();
		WaterShock.discharge(h.getLevel(), p);
		h.runAfterDelay(4, () -> {
			check(h, p.getHealth() == before - 1, "vita da " + before + " a " + p.getHealth());
			h.succeed();
		});
	}
}
