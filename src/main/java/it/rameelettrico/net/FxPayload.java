package it.rameelettrico.net;

import it.rameelettrico.RameElettrico;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: un effetto elettrico disegnato dal client (mai particelle).
 *
 * @param kind     {@link #LINE} linea frastagliata, {@link #FLASH} lampo di luce, {@link #WAVE} onda d'urto, {@link #SPARKS} scintille
 * @param pts      punti (x,y,z,...): per LINE la linea spezzata, per gli altri il centro
 * @param color    colore del bagliore (0xRRGGBB); il nucleo è sempre quasi bianco
 * @param life     durata in tick
 * @param width    LINE: spessore · FLASH: raggio · WAVE: raggio finale · SPARKS: velocità
 * @param jag      quanto è frastagliato (0 = liscio, 1 = fulmine)
 * @param count    LINE: ramificazioni · SPARKS: quante scintille
 * @param closed   la linea si richiude (anelli, catene)
 * @param reveal   tick in cui la linea "scocca" dall'inizio alla fine (0 = subito intera)
 */
public record FxPayload(int kind, float[] pts, int color, int life, float width, float jag, int count, boolean closed, int reveal, int seed)
	implements CustomPacketPayload {
	public static final int LINE = 0, FLASH = 1, WAVE = 2, SPARKS = 3;
	public static final Type<FxPayload> TYPE = new Type<>(RameElettrico.id("fx"));
	public static final StreamCodec<FriendlyByteBuf, FxPayload> CODEC = StreamCodec.of(FxPayload::write, FxPayload::read);

	private static void write(FriendlyByteBuf buf, FxPayload p) {
		buf.writeVarInt(p.kind);
		buf.writeVarInt(p.pts.length);
		for (float f : p.pts) buf.writeFloat(f);
		buf.writeInt(p.color);
		buf.writeVarInt(p.life);
		buf.writeFloat(p.width);
		buf.writeFloat(p.jag);
		buf.writeVarInt(p.count);
		buf.writeBoolean(p.closed);
		buf.writeVarInt(p.reveal);
		buf.writeInt(p.seed);
	}

	private static FxPayload read(FriendlyByteBuf buf) {
		int kind = buf.readVarInt();
		int n = Math.min(buf.readVarInt(), 3 * 256);
		float[] pts = new float[n];
		for (int i = 0; i < n; i++) pts[i] = buf.readFloat();
		return new FxPayload(kind, pts, buf.readInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
