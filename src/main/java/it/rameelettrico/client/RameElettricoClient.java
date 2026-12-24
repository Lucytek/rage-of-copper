package it.rameelettrico.client;

import it.rameelettrico.ModComponents;
import it.rameelettrico.RameElettrico;
import it.rameelettrico.block.ModBlocks;
import it.rameelettrico.item.Infused;
import it.rameelettrico.item.InfusedPickaxeItem;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Effects;
import it.rameelettrico.net.CinePayload;
import it.rameelettrico.net.FxPayload;
import it.rameelettrico.net.ShockPayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Punto di ingresso del client: finestra, pacchetti in arrivo, disegno degli effetti. */
@Mod(value = RameElettrico.MOD_ID, dist = Dist.CLIENT)
public class RameElettricoClient {
	public RameElettricoClient(IEventBus modBus) {
		modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModBlocks.ALTAR_MENU, AltarScreen::new));
		modBus.addListener((RegisterRenderPipelinesEvent event) -> event.registerPipeline(GlowRender.PIPELINE));
		// effetto a schermo quando un altro giocatore ti colpisce con un'arma infusa
		modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(RameElettrico.id("shock"), ShockOverlay::render));
		modBus.addListener(RameElettricoClient::registerPayloads);

		NeoForge.EVENT_BUS.addListener(BoltRenderer::render);
		NeoForge.EVENT_BUS.addListener(CrackRenderer::render);
		NeoForge.EVENT_BUS.addListener(RameElettricoClient::tick);
		NeoForge.EVENT_BUS.addListener(RameElettricoClient::tooltip);
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
			BoltRenderer.clear();
			CinematicCamera.stop();
		});
	}

	private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
		event.register(ShockPayload.TYPE, (payload, ctx) -> ShockOverlay.trigger(payload.ticks()));
		event.register(CinePayload.TYPE, (payload, ctx) -> CinematicCamera.start(payload));
		event.register(FxPayload.TYPE, (payload, ctx) -> BoltRenderer.add(payload));
	}

	private static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		ShockOverlay.tick();
		if (!mc.isPaused()) BoltRenderer.tick();
		pickaxeSparks(mc);
	}

	private static void tooltip(ItemTooltipEvent event) {
		ItemStack stack = event.getItemStack();
		if (!(stack.getItem() instanceof Infused inf)) return;
		List<Component> lines = event.getToolTip();
		lines.add(1, Component.translatable("tooltip.rame_elettrico.charge", Charge.shown(stack), inf.maxCharge()).withStyle(ChatFormatting.AQUA));
		if (inf.gold()) lines.add(2, Component.translatable("tooltip.rame_elettrico.gold").withStyle(ChatFormatting.GOLD));
	}

	/** Modalità veloce del piccone: scintille disegnate (non particelle) nelle crepe del blocco che stai rompendo. */
	private static void pickaxeSparks(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.isPaused()) return;
		ItemStack st = mc.player.getMainHandItem();
		if (!(st.getItem() instanceof InfusedPickaxeItem)) return;
		if (st.getOrDefault(ModComponents.MINING_BOOST, 0F) < 0.5F || !mc.gameMode.isDestroying()) return;
		HitResult hr = mc.hitResult;
		if (!(hr instanceof BlockHitResult bhr) || hr.getType() != HitResult.Type.BLOCK) return;
		BlockPos pos = bhr.getBlockPos();
		Direction face = bhr.getDirection();
		RandomSource r = mc.level.getRandom();
		Vec3 c = Vec3.atCenterOf(pos);
		if (mc.level.getGameTime() % 3 != 0) return;
		double u = (r.nextDouble() - 0.5) * 0.9, v = (r.nextDouble() - 0.5) * 0.9;
		Vec3 p = c.add(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(0.52));
		if (face.getAxis() == Direction.Axis.X) p = p.add(0, u, v);
		else if (face.getAxis() == Direction.Axis.Y) p = p.add(u, 0, v);
		else p = p.add(u, v, 0);
		float[] at = {(float) p.x, (float) p.y, (float) p.z};
		BoltRenderer.add(new FxPayload(FxPayload.SPARKS, at, Effects.RGB_CYAN, 8, 0.08F, 0, 6, false, 0, r.nextInt()));
	}
}
