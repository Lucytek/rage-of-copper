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
		ctx.runOnClient(mc -> mc.getToastManager().clear());
		ctx.waitTick();
		ctx.takeScreenshot(name);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1600, 900);
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getClientWorld().waitForChunksRender();
			TestServerContext s = sp.getServer();
			s.runCommand("gamemode creative @a");
			s.runCommand("time set noon");
			s.runCommand("tp @a 0.5 -60 0.5 0 29");
			s.runCommand("setblock 0 -60 2 rame_elettrico:oxidized_altar");
			s.runCommand("setblock 2 -60 2 rame_elettrico:tesla_coil");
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
			ctx.runOnClient(mc -> mc.options.hideGui = true);

			// menu creativo della mod
			ctx.runOnClient(mc -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true)));
			ctx.waitTicks(10);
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
					if (lvl.getBlockState(bp).is(net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER)) System.out.println("[PROVA] rame ossidato piazzato in " + bp);
				}
			});
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
			ctx.waitTicks(8);
			ctx.getInput().pressKey(o -> o.keyUse);
			ctx.waitTicks(8);
			ctx.runOnClient(mc -> System.out.println("[PROVA] slot 0 dopo ritiro: " + mc.player.getInventory().getItem(0)));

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
				for (int i = 0; i < 3; i++) inv.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OXIDIZED_COPPER));
				for (int i = 3; i < 9; i++) inv.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_BLOCK));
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
			ctx.waitTicks(3);
			s.runCommand("tp @a 10.5 -58 4.5 180 25");
			ctx.waitTicks(4);
			shot(ctx, "30_lancia_campo");
			ctx.waitTicks(14);
			shot(ctx, "31_lancia_campo_dopo");
			ctx.waitTicks(40);
			s.runOnServer(srv -> {
				for (var e : srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(0, -62, -15, 20, -55, 5), e -> true))
					System.out.println("[PROVA] lancia " + e.getTags() + " x=" + e.getX() + " z=" + e.getZ() + " vita=" + e.getHealth());
			});
			s.runCommand("kill @e[type=husk]");

			// ---- MARTELLO: colpo dall'alto con i fulmini veri ----
			s.runCommand("item replace entity @a hotbar.4 with rame_elettrico:infused_mace");
			s.runCommand("summon husk 20.5 -60 0.5 {NoAI:1b,Health:100f,Attributes:[{id:\"max_health\",base:100}]}");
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
			s.runCommand("tp @a 20.5 -60 6.5 180 5");
			ctx.waitTicks(2);
			shot(ctx, "40_martello_fulmine");
			ctx.waitTicks(5);
			shot(ctx, "41_martello_fulmine2");
			ctx.waitTicks(30);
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
			});		}
	}
}
