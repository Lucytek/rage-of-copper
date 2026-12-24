package it.rameelettrico.logic;

import it.rameelettrico.net.CinePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Colpo dall'alto col martello: scena di 2 secondi a tempo normale. La telecamera esce di tre quarti,
 * il giocatore schiaccia il martello sul mob mentre cadono i fulmini uno dopo l'altro, poi torna la visuale normale.
 */
public final class Cinematic {
	public static final int MILLIS = 2400;
	/** Tick fra un fulmine e l'altro durante la scena. */
	public static final int STRIKE_EVERY = 6;
	/** Il primo fulmine cade quando il martello tocca il mob nella posa. */
	public static final int FIRST_STRIKE = 10;

	private Cinematic() {}

	public static void start(ServerPlayer player, Vec3 target) {
		PacketDistributor.sendToPlayer(player, new CinePayload(target.x, target.y, target.z, MILLIS));
	}
}