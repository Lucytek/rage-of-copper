package it.rameelettrico.client;

import it.rameelettrico.ModComponents;
import it.rameelettrico.RameElettrico;
import it.rameelettrico.block.ModBlocks;
import it.rameelettrico.item.Infused;
import it.rameelettrico.item.InfusedPickaxeItem;
import it.rameelettrico.logic.Charge;
import it.rameelettrico.logic.Effects;
import it.rameelettrico.net.FxPayload;
import it.rameelettrico.net.ShockPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class RameElettricoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModBlocks.ALTAR_MENU, AltarScreen::new);
		BlockRenderLayerMap.putBlock(ModBlocks.TESLA_COIL, ChunkSectionLayer.CUTOUT);

		// effetto a schermo quando un altro giocatore ti colpisce con un'arma infusa
		ClientPlayNetworking.registerGlobalReceiver(ShockPayload.TYPE, (payload, ctx) -> ShockOverlay.trigger(payload.ticks()));
		HudElementRegistry.addLast(RameElettrico.id("shock"), ShockOverlay::render);
		HudElementRegistry.addLast(RameElettrico.id("cine"), CinematicCamera::renderHud);
		ClientPlayNetworking.registerGlobalReceiver(it.rameelettrico.net.CinePayload.TYPE, (payload, ctx) -> CinematicCamera.start(payload));
		// fulmini disegnati
		ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE, (payload, ctx) -> BoltRenderer.add(payload));
		WorldRenderEvents.BEFORE_ENTITIES.register(BoltRenderer::render);
		WorldRenderEvents.BEFORE_ENTITIES.register(CrackRenderer::render);
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { BoltRenderer.clear(); CinematicCamera.stop(); });

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			ShockOverlay.tick();
			if (!mc.isPaused()) BoltRenderer.tick();
			pickaxeSparks(mc);
		});

		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
			if (!(stack.getItem() instanceof Infused inf)) return;
			lines.add(1, Component.translatable("tooltip.rame_elettrico.charge", Charge.shown(stack), inf.maxCharge()).withStyle(ChatFormatting.AQUA));
			if (inf.gold()) lines.add(2, Component.translatable("tooltip.rame_elettrico.gold").withStyle(ChatFormatting.GOLD));
		});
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
