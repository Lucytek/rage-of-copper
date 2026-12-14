package it.rameelettrico.net;

import it.rameelettrico.RameElettrico;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;

/** Server → client: parte la scena del colpo dall'alto col martello, lunga {@code millis} millisecondi. */
public record CinePayload(double x, double y, double z, int millis) implements CustomPacketPayload {
	public static final Type<CinePayload> TYPE = new Type<>(RameElettrico.id("cine"));
	public static final StreamCodec<FriendlyByteBuf, CinePayload> CODEC = StreamCodec.of(
		(buf, p) -> { buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z); buf.writeVarInt(p.millis); },
		buf -> new CinePayload(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}