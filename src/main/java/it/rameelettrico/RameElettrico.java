package it.rameelettrico;

import it.rameelettrico.block.ModBlocks;
import it.rameelettrico.item.ModItems;
import it.rameelettrico.logic.HitLogic;
import it.rameelettrico.logic.Mining;
import it.rameelettrico.logic.Sched;
import it.rameelettrico.net.ShockPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.Identifier;

/** Armi al rame elettrico: punto di ingresso comune (server e client). */
public class RameElettrico implements ModInitializer {
	public static final String MOD_ID = "rame_elettrico";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.init();
		ModComponents.init();
		ModItems.init();
		ModBlocks.init();
		PayloadTypeRegistry.clientboundPlay().register(ShockPayload.TYPE, ShockPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(it.rameelettrico.net.CinePayload.TYPE, it.rameelettrico.net.CinePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(it.rameelettrico.net.FxPayload.TYPE, it.rameelettrico.net.FxPayload.CODEC);
		Sched.init();
		HitLogic.init();
		Mining.init();
	}
}
