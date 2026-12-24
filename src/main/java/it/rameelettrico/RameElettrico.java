package it.rameelettrico;

import it.rameelettrico.block.ModBlocks;
import it.rameelettrico.item.ModItems;
import it.rameelettrico.logic.HitLogic;
import it.rameelettrico.logic.Mining;
import it.rameelettrico.logic.Sched;
import it.rameelettrico.net.CinePayload;
import it.rameelettrico.net.FxPayload;
import it.rameelettrico.net.ShockPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Armi al rame elettrico: punto di ingresso comune (server e client). */
@Mod(RameElettrico.MOD_ID)
public class RameElettrico {
	public static final String MOD_ID = "rame_elettrico";
	/** Da cambiare quando cambia il formato dei pacchetti: server e client devono avere la stessa. */
	private static final String NETWORK_VERSION = "1";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public RameElettrico(IEventBus modBus) {
		modBus.addListener(RameElettrico::registerContent);
		modBus.addListener(RameElettrico::registerPayloads);
		Sched.init();
		HitLogic.init();
		Mining.init();
	}

	/** I registri sono tutti aperti durante questa fase: si riempiono insieme, al primo passaggio (i blocchi). */
	private static void registerContent(RegisterEvent event) {
		if (!event.getRegistryKey().equals(Registries.BLOCK)) return;
		ModSounds.init();
		ModComponents.init();
		ModItems.init();
		ModBlocks.init();
	}

	/** Chi li riceve sta in RameElettricoClient, così il server non carica classi del client. */
	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		event.registrar(NETWORK_VERSION)
			.playToClient(ShockPayload.TYPE, ShockPayload.CODEC)
			.playToClient(CinePayload.TYPE, CinePayload.CODEC)
			.playToClient(FxPayload.TYPE, FxPayload.CODEC);
	}
}
