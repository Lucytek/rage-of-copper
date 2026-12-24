package it.rameelettrico.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/** Prova automatica: apre un mondo, usa armi e blocchi della mod e scatta foto (build/run/clientGameTest/screenshots). */
public class ProvaInGioco implements FabricClientGameTest {
	private static void hit(ClientGameTestContext ctx, String what) {
		ctx.runOnClient(mc -> System.out.println("[PROVA] " + what + ": " + mc.hitResult.getType() + " " + mc.hitResult.getLocation()));
	}

	/** Foto pulita: niente notifiche in alto. */
	private static void shot(ClientGameTestContext ctx, String name) {
		ctx.runOnClient(mc -> mc.gui.toastManager().clear());
		ctx.waitTick();
		ctx.takeScreenshot(name);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1600, 900);
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext s = sp.getServer();
			s.runCommand("gamemode creative @a");
			s.runCommand("time set noon");
			s.runCommand("tp @a 0.5 -60 0.5 0 29");
			s.runCommand("setblock 0 -60 2 rame_elettrico:oxidized_altar");
			s.runCommand("setblock 2 -60 2 rame_elettrico:tesla_coil");
			String solo = System.getenv("RAME_SOLO");
			if (solo != null && !solo.isEmpty()) {
				// prova mirata: solo le parti indicate (es. RAME_SOLO=martello,acqua)
				if (solo.contains("altare")) altare(ctx, s);
				if (solo.contains("piccone")) piccone(ctx, s);
				if (solo.contains("trial")) trial(ctx, s);
				if (solo.contains("martello")) martello(ctx, s);
				if (solo.contains("acqua")) acqua(ctx, s);
				return;
			}
			// barra: una piena (non deve vedersi), una a metà, una quasi vuota
			s.runCommand("item replace entity @a hotbar.0 with rame_elettrico:infused_iron_sword");
			s.runCommand("item replace entity @a hotbar.1 with rame_elettrico:infused_golden_axe[rame_elettrico:charge=400f,custom_model_data={floats:[0.51f]}]");
			s.runCommand("item replace entity @a hotbar.2 with rame_elettrico:infused_iron_pickaxe");
			s.runCommand("item replace entity @a hotbar.3 with rame_elettrico:infused_golden_spear[rame_elettrico:charge=60f,custom_model_data={floats:[0.08f]}]");
			s.runCommand("item replace entity @a hotbar.4 with rame_elettrico:infused_mace[rame_elettrico:charge=0f,custom_model_data={floats:[0f]}]");
			s.runCommand("item replace entity @a hotbar.5 with minecraft:iron_sword");
			s.runCommand("item replace entity @a hotbar.6 with minecraft:oxidized_copper 16");
			ctx.waitTicks(30);
			shot(ctx, "01_barra");
			// da qui foto senza interfaccia, come con F1
			ctx.runOnClient(mc -> mc.gui.hud.toggle());

			// menu creativo della mod
			ctx.runOnClient(mc -> {
				try {
					var f = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
					f.setAccessible(true);
					f.set(null, it.rameelettrico.block.ModBlocks.TAB);
				} catch (Exception e) { System.out.println("[PROVA] scheda campo: " + e); }
				mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true));
			});
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> {
				try {
					var m = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
					m.setAccessible(true);
					m.invoke(mc.gui.screen(), it.rameelettrico.block.ModBlocks.TAB);
				} catch (Exception e) { System.out.println("[PROVA] scheda: " + e); }
			});
			ctx.waitTicks(5);
			shot(ctx, "04_menu_creativo");
			ctx.setScreen(() -> null);

			// altare a mano vuota: la finestra deve dire cosa manca
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
			ctx.waitTicks(5);
			hit(ctx, "altare");
			ctx.getInput().pressKey(o -> o.keyUse);
			ctx.waitTicks(15);
			shot(ctx, "05_altare");
			ctx.setScreen(() -> null);

			// bobina: spada scarica a 100, poi rame ossidato
			s.runCommand("item replace entity @a hotbar.0 with rame_elettrico:infused_iron_sword[rame_elettrico:charge=100f,custom_model_data={floats:[0.13f]}]");
			s.runCommand("tp @a 0.5 -60 0.5 -45 22");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			ctx.waitTicks(3);
			hit(ctx, "bobina");
			ctx.getInput().pressKey(o -> o.keyUse);
			ctx.waitTicks(15);
			shot(ctx, "06_bobina_arma");
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(6));
			ctx.waitTicks(3);
			hit(ctx, "bobina rame");
			ctx.getInput().pressKey(o -> o.keyUse);
			ctx.waitTicks(4);
			s.runCommand("tp @a 2.2 -59.7 -0.4 -6 13");
			ctx.waitTicks(6);
			shot(ctx, "07_bobina_blocco_cade");
			ctx.waitTicks(50);
			shot(ctx, "07b_bobina_inizio");
			ctx.waitTicks(55);
			shot(ctx, "08_bobina_intensa");
			ctx.waitTicks(37);
			shot(ctx, "08b_bobina_quasi");
			ctx.waitTicks(8);
			shot(ctx, "09_bobina_scoppio");
			ctx.waitTicks(45);
			shot(ctx, "09b_bobina_dopo");
			s.runCommand("tp @a 0.5 -60 0.5 -45 22");
			ctx.waitTicks(5);
			sp.getServer().runOnServer(srv -> {
				var lvl = srv.overworld();
				for (int x = -4; x <= 5; x++) for (int y = -61; y <= -57; y++) for (int z = -4; z <= 5; z++) {
					var bp = new net.minecraft.core.BlockPos(x, y, z);
					if (lvl.getBlockState(bp).is(net.minecraft.world.level.block.Blocks.COPPER_BLOCK.weathering().oxidized())) System.out.println("[PROVA] rame ossidato piazzato in " + bp);
				}
			});
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
			ctx.waitTicks(8);
			ctx.getInput().pressKey(o -> o.keyUse);
			ctx.waitTicks(8);
			ctx.runOnClient(mc -> System.out.println("[PROVA] slot 0 dopo ritiro: " + mc.player.getInventory().getItem(0)));

			// parte alta invisibile sopra bobina e altare
			s.runOnServer(srv -> {
				var lvl = srv.overworld();
				for (int x = -4; x <= 5; x++) for (int z = -4; z <= 5; z++) {
					var bp = new net.minecraft.core.BlockPos(x, -60, z);
					var st = lvl.getBlockState(bp);
					if (st.is(it.rameelettrico.block.ModBlocks.ALTAR) || st.is(it.rameelettrico.block.ModBlocks.TESLA_COIL))
						System.out.println("[PROVA] sopra " + st.getBlock() + ": " + lvl.getBlockState(bp.above()).getBlock());
				}
			});

			// colpo caricato della spada su un mob fermo
			s.runCommand("summon husk 0.5 -60 -2.5 {NoAI:1b,Health:200f,Attributes:[{id:\"max_health\",base:200}]}");
			s.runCommand("tp @a 0.5 -60 0.5 180 15");
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			ctx.waitTicks(30);
			hit(ctx, "mob");
			ctx.getInput().pressKey(o -> o.keyAttack);
			ctx.waitTicks(2);
			shot(ctx, "10_spada_colpo");
			ctx.waitTicks(10);
			shot(ctx, "11_spada_catene");
			s.runCommand("kill @e[type=husk]");

			// ---- ALTARE: arma che volteggia durante l'infusione ----
			s.runCommand("tp @a 1.9 -59.9 -0.4 25 2");
			s.runOnServer(srv -> {
				var be = (it.rameelettrico.block.AltarBlockEntity) srv.overworld().getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 2));
				var inv = be.inventory();
				for (int i = 0; i < 3; i++) inv.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_BLOCK.weathering().oxidized()));
				for (int i = 3; i < 9; i++) inv.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_BLOCK.weathering().unaffected()));
				inv.setItem(4, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_AXE));
			});
			ctx.waitTicks(30);
			shot(ctx, "20_altare_riposo");
			s.runOnServer(srv -> {
				var be = (it.rameelettrico.block.AltarBlockEntity) srv.overworld().getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 2));
				be.tryStart(srv.getPlayerList().getPlayers().get(0));
			});
			ctx.waitTicks(25);
			shot(ctx, "21_altare_inizio");
			ctx.waitTicks(40);
			shot(ctx, "22_altare_meta");
			ctx.waitTicks(28);
			shot(ctx, "23_altare_fine");
			ctx.waitTicks(40);
			shot(ctx, "24_altare_ascia_infusa");
			s.runOnServer(srv -> {
				var be = (it.rameelettrico.block.AltarBlockEntity) srv.overworld().getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 2));
				System.out.println("[PROVA] centro altare dopo: " + be.inventory().getItem(4));
				System.out.println("[PROVA] display altare: " + srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new net.minecraft.world.phys.AABB(-3, -62, -1, 4, -55, 5), e -> true).size());
			});

			// ---- LANCIA: campo elettrico di 3 blocchi ----
			s.runCommand("gamemode survival @a");
			s.runCommand("effect give @a resistance 300 4 true");
			s.runCommand("item replace entity @a hotbar.7 with minecraft:copper_ingot 64");
			s.runCommand("item replace entity @a hotbar.3 with rame_elettrico:infused_iron_spear");
			s.runCommand("tp @a 10.5 -60 0.5 180 8");
			s.runCommand("summon husk 10.5 -60 -3.5 {NoAI:1b,Health:100f,Attributes:[{id:\"max_health\",base:100}],Tags:[\"prova\"]}");
			s.runCommand("summon husk 12.5 -60 -4.5 {NoAI:1b,Health:100f,Attributes:[{id:\"max_health\",base:100}],Tags:[\"prova\"]}");
			s.runCommand("summon husk 8.5 -60 -5.0 {NoAI:1b,Health:100f,Attributes:[{id:\"max_health\",base:100}],Tags:[\"prova\"]}");
			s.runCommand("summon husk 10.5 -60 -10.5 {NoAI:1b,Health:100f,Attributes:[{id:\"max_health\",base:100}],Tags:[\"lontano\"]}");
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(3));
			ctx.waitTicks(20);
			ctx.getInput().holdKeyFor(o -> o.keyUse, 36);
			ctx.waitTicks(10);
			shot(ctx, "30_lancia_campo_prima_persona");
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(6);
			shot(ctx, "31_lancia_campo_terza_persona");
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			ctx.waitTicks(40);
			s.runOnServer(srv -> {
				for (var e : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(0, -62, -15, 20, -55, 5), e -> true))
					System.out.println("[PROVA] lancia " + e.entityTags() + " x=" + e.getX() + " z=" + e.getZ() + " vita=" + e.getHealth());
			});
			s.runCommand("kill @e[type=husk]");

			martello(ctx, s);


			// ---- FACCE DI SOTTO di altare e bobina ----
			s.runCommand("setblock 0 -52 -8 rame_elettrico:oxidized_altar");
			s.runCommand("setblock 2 -52 -8 rame_elettrico:tesla_coil");
			s.runCommand("tp @a 1.2 -57.5 -5.0 180 -50");
			ctx.waitTicks(30);
			shot(ctx, "50_facce_sotto");

			piccone(ctx, s);
			acqua(ctx, s);


			// ---- ARMATURA DI RAME: paga lei al posto dei lingotti, un pezzo alla volta ----
			s.runCommand("clear @a minecraft:copper_ingot");
			s.runCommand("item replace entity @a armor.head with minecraft:copper_helmet");
			s.runCommand("item replace entity @a armor.feet with minecraft:copper_boots");
			s.runOnServer(srv -> {
				var p = srv.getPlayerList().getPlayers().get(0);
				System.out.println("[PROVA] armatura prima: rame disponibile=" + it.rameelettrico.logic.Copper.count(p));
				for (int i = 0; i < 4; i++) {
					it.rameelettrico.logic.Copper.take(p, 1);
					System.out.println("[PROVA] armatura dopo " + (i + 1) + ": elmo=" + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getDamageValue()
						+ "/" + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getMaxDamage()
						+ " stivali=" + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).getDamageValue()
						+ "/" + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).getMaxDamage()
						+ " lingotti=" + it.rameelettrico.logic.Copper.ingots(p));
				}
			});

			trial(ctx, s);
		}
	}

	/** Piccone: crepe e scintille del colore dei fulmini in modalità veloce. */
	private static void piccone(ClientGameTestContext ctx, TestServerContext s) {
		s.runCommand("gamemode survival @a");
		s.runCommand("item replace entity @a hotbar.7 with minecraft:copper_ingot 64");
		s.runCommand("item replace entity @a hotbar.2 with rame_elettrico:infused_iron_pickaxe");
		s.runCommand("fill 40 -59 -14 40 -59 -1 minecraft:stone");
		s.runCommand("fill 40 -58 -14 40 -58 -1 minecraft:barrier");
		s.runCommand("setblock 40 -59 -13 minecraft:deepslate");
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
		for (int i = 0; i < 12; i++) {
			s.runCommand("tp @a 40.5 -60 " + (0.5 - i) + " 180 20");
			ctx.waitTicks(4);
			ctx.getInput().holdKeyFor(o -> o.keyAttack, 18);
			ctx.waitTicks(2);
		}
		s.runCommand("tp @a 40.5 -60 -11.5 180 20");
		ctx.waitTicks(4);
		s.runCommand("setblock 40 -59 -13 minecraft:obsidian");
		ctx.getInput().holdKey(o -> o.keyAttack);
		ctx.waitTicks(40);
		shot(ctx, "60_piccone_crepe");
		ctx.waitTicks(60);
		shot(ctx, "61_piccone_crepe2");
		ctx.getInput().releaseKey(o -> o.keyAttack);
		ctx.runOnClient(mc -> System.out.println("[PROVA] piccone boost=" + mc.player.getMainHandItem().get(it.rameelettrico.ModComponents.MINING_BOOST)));
	}

	private static void clicRisultato(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, it.rameelettrico.block.AltarMenu.RESULT, 0,
			net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player));
	}

	/** Finestra dell'altare: vuota, ricetta completa, pochi livelli, infusione in corso, arma finita e presa. */
	private static void altare(ClientGameTestContext ctx, TestServerContext s) {
		// in italiano: la foto della ricetta va nel README
		ctx.runOnClient(mc -> {
			mc.getLanguageManager().setSelected("it_it");
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
		});
		s.runCommand("gamemode survival @a");
		s.runCommand("item replace entity @a hotbar.0 with minecraft:iron_sword");
		s.runCommand("item replace entity @a hotbar.1 with minecraft:oxidized_copper 3");
		s.runCommand("item replace entity @a hotbar.2 with minecraft:copper_block 5");
		s.runCommand("experience set @a 12 levels");
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
		ctx.waitTicks(20);
		hit(ctx, "altare");
		ctx.getInput().pressKey(o -> o.keyUse);
		ctx.waitTicks(10);
		shot(ctx, "80_altare_vuoto");
		// Maiusc+clic sui tre slot della barra rapida
		for (int i = 0; i < 3; i++) {
			int slot = 37 + i;
			ctx.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0,
				net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player));
			ctx.waitTicks(2);
		}
		ctx.waitTicks(5);
		shot(ctx, "81_altare_ricetta");
		s.runCommand("experience set @a 8 levels");
		ctx.waitTicks(5);
		shot(ctx, "82_altare_pochi_livelli");
		s.runCommand("experience set @a 12 levels");
		ctx.waitTicks(3);
		clicRisultato(ctx);
		ctx.waitTicks(50);
		shot(ctx, "83_altare_infusione");
		ctx.waitTicks(65);
		shot(ctx, "84_altare_finito");
		clicRisultato(ctx);
		ctx.waitTicks(3);
		ctx.runOnClient(mc -> System.out.println("[PROVA] altare arma in mano: " + mc.player.containerMenu.getCarried() + " livelli=" + mc.player.experienceLevel));
		ctx.setScreen(() -> null);
		s.runCommand("gamemode creative @a");
	}

	private static void trial(ClientGameTestContext ctx, TestServerContext s) {
		{
			// ---- TRIAL CHAMBER: altare e bobina in una stanza (probabilità forzata al 100% per la prova) ----
			s.runCommand("gamemode spectator @a");
			s.runOnServer(srv -> {
				it.rameelettrico.world.TrialChamberMachines.ALTAR_CHANCE = 1F;
				it.rameelettrico.world.TrialChamberMachines.COIL_CHANCE = 1F;
				it.rameelettrico.world.TrialChamberMachines.DEBUG = true;
			});
			s.runCommand("forceload add 220 220 380 380");
			ctx.waitTicks(60);
			s.runOnServer(srv -> {
				try {
					var lvl = srv.overworld();
					var holder = lvl.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
						.getOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.TRIAL_CHAMBERS);
					int r = net.minecraft.server.commands.PlaceCommand.placeStructure(srv.createCommandSourceStack().withLevel(lvl), holder, new net.minecraft.core.BlockPos(300, -30, 300));
					System.out.println("[PROVA] trial place risultato=" + r);
				} catch (Exception e) {
					System.out.println("[PROVA] trial place errore: " + e);
				}
			});
			ctx.waitTicks(40);
			final double[] found = new double[6];
			s.runOnServer(srv -> {
				var lvl = srv.overworld();
				int n = 0;
				for (int x = 220; x <= 380; x++) for (int z = 220; z <= 380; z++) for (int y = -63; y <= 10; y++) {
					var st = lvl.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
					if (st.is(it.rameelettrico.block.ModBlocks.ALTAR) || st.is(it.rameelettrico.block.ModBlocks.TESLA_COIL)) {
						System.out.println("[PROVA] trial: " + st.getBlock() + " in " + x + " " + y + " " + z + " sopra=" + lvl.getBlockState(new net.minecraft.core.BlockPos(x, y + 1, z)).getBlock());
						if (n < 2) { found[n * 3] = x; found[n * 3 + 1] = y; found[n * 3 + 2] = z; }
						n++;
					}
				}
				System.out.println("[PROVA] trial: macchine trovate " + n);
				it.rameelettrico.world.TrialChamberMachines.ALTAR_CHANCE = 0.35F;
				it.rameelettrico.world.TrialChamberMachines.COIL_CHANCE = 0.35F;
			});
			for (int k = 0; k < 2; k++) {
				if (found[k * 3] == 0) continue;
				s.runCommand("tp @a " + (found[k * 3] + 3.2) + " " + (found[k * 3 + 1] + 1.2) + " " + (found[k * 3 + 2] + 3.2) + " 135 22");
				ctx.waitTicks(40);
				shot(ctx, "70_trial_" + k);
			}		}
	}

	private static void martello(ClientGameTestContext ctx, TestServerContext s) {
		{
			// ---- MARTELLO: colpo dall'alto con i fulmini veri ----
			s.runCommand("item replace entity @a hotbar.4 with rame_elettrico:infused_mace");
			s.runCommand("summon husk 20.5 -60 0.5 {NoAI:1b,Health:400f,Attributes:[{id:\"max_health\",base:400}]}");
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(4));
			ctx.waitTicks(10);
			s.runCommand("tp @a 20.5 -52 2.3 180 60");
			boolean colpito = false;
			for (int i = 0; i < 60 && !colpito; i++) {
				ctx.waitTick();
				boolean ok = ctx.computeOnClient(mc -> mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.ENTITY && mc.player.fallDistance > 3.2);
				if (ok) {
					ctx.getInput().pressKey(o -> o.keyAttack);
					colpito = true;
				}
			}
			System.out.println("[PROVA] martello colpito=" + colpito);
			ctx.waitTicks(1);
			shot(ctx, "42_cinematica_inizio");
			ctx.waitTicks(4);
			shot(ctx, "43_cinematica_alza");
			ctx.waitTicks(6);
			shot(ctx, "44_cinematica_fulmine1");
			ctx.waitTicks(8);
			shot(ctx, "45_cinematica_fulmine3");
			ctx.waitTicks(10);
			shot(ctx, "46_cinematica_fine");
			ctx.waitTicks(14);
			shot(ctx, "47_cinematica_dopo");
			ctx.waitTicks(20);
			s.runOnServer(srv -> {
				for (var e : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(15, -62, -5, 25, -55, 5), e -> true))
					System.out.println("[PROVA] martello husk vita=" + e.getHealth() + " fuoco=" + e.isOnFire());
			});
			// martello da 1 blocco di caduta: niente fulmini, solo colpo normale
			s.runCommand("kill @e[type=husk]");
			s.runCommand("summon husk 30.5 -60 0.5 {NoAI:1b}");
			s.runCommand("tp @a 30.5 -58.2 2.3 180 60");
			boolean basso = false;
			for (int i = 0; i < 30 && !basso; i++) {
				ctx.waitTick();
				boolean ok = ctx.computeOnClient(mc -> mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.ENTITY && mc.player.getY() < -58.4);
				if (ok) { ctx.getInput().pressKey(o -> o.keyAttack); basso = true; }
			}
			ctx.waitTicks(25);
			s.runOnServer(srv -> {
				for (var e : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(25, -62, -5, 36, -55, 6), e -> true))
					System.out.println("[PROVA] martello da poco colpito=" + true + " vita=" + e.getHealth() + " (fulmini se < 10)");
			});
			s.runCommand("kill @e[type=husk]");
			s.runCommand("gamemode creative @a");
		}
	}

	private static void acqua(ClientGameTestContext ctx, TestServerContext s) {
		{
			// ---- ACQUA: la scossa si propaga per 7 blocchi ----
			s.runCommand("gamemode survival @a");
			s.runCommand("effect clear @a");
			s.runCommand("fill 52 -61 -8 68 -60 8 minecraft:water");
			s.runCommand("item replace entity @a hotbar.0 with rame_elettrico:infused_iron_sword");
			s.runCommand("item replace entity @a hotbar.7 with minecraft:copper_ingot 64");
			s.runCommand("summon husk 60.5 -61 -1.5 {NoAI:1b,Tags:[\"acqua\"]}");
			s.runCommand("summon husk 64.5 -61 2.5 {NoAI:1b,Tags:[\"acqua\"]}");
			s.runCommand("summon husk 55.5 -61 4.5 {NoAI:1b,Tags:[\"acqua\"]}");
			s.runCommand("summon husk 60.5 -60 14.5 {NoAI:1b,Tags:[\"fuori\"]}");
			s.runCommand("tp @a 60.5 -61 0.5 180 10");
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			ctx.waitTicks(30);
			s.runOnServer(srv -> System.out.println("[PROVA] acqua prima: giocatore=" + srv.getPlayerList().getPlayers().get(0).getHealth()));
			hit(ctx, "acqua");
			ctx.getInput().pressKey(o -> o.keyAttack);
			ctx.waitTicks(3);
			shot(ctx, "65_acqua_scossa");
			ctx.waitTicks(5);
			shot(ctx, "66_acqua_scossa2");
			ctx.waitTicks(5);
			shot(ctx, "67_acqua_scossa3");
			ctx.waitTicks(20);
			s.runOnServer(srv -> {
				for (var e : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(45, -63, -15, 75, -55, 20), e -> true))
					System.out.println("[PROVA] acqua " + e.entityTags() + " vita=" + e.getHealth());
				System.out.println("[PROVA] acqua dopo: giocatore=" + srv.getPlayerList().getPlayers().get(0).getHealth());
			});
			s.runCommand("kill @e[type=husk]");
		}
	}
}
