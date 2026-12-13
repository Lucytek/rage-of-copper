package it.rameelettrico;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

/** Dati salvati sulle armi infuse. */
public final class ModComponents {
	/** Carica elettrica attuale (0..carica massima). Decimale perché l'oro consuma 1,7 a colpo. */
	public static final DataComponentType<Float> CHARGE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, RameElettrico.id("charge"),
		DataComponentType.<Float>builder().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

	/** Boost del piccone (0..0,5 = +50% di velocità). Sincronizzato col client perché la velocità di scavo si calcola anche lì. */
	public static final DataComponentType<Float> MINING_BOOST = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, RameElettrico.id("mining_boost"),
		DataComponentType.<Float>builder().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

	private ModComponents() {}

	public static void init() {}
}
