package it.rameelettrico.net;

import it.rameelettrico.RameElettrico;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: "sei stato elettrizzato da un altro giocatore", mostra l'effetto a schermo per {@code ticks}. */
public record ShockPayload(int ticks) implements CustomPacketPayload {
	public static final Type<ShockPayload> TYPE = new Type<>(RameElettrico.id("shock"));
	public static final StreamCodec<FriendlyByteBuf, ShockPayload> CODEC = ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(ShockPayload::new, ShockPayload::ticks);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
