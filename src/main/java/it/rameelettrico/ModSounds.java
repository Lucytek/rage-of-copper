package it.rameelettrico;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Suoni della mod. Per ora sono suoni vanilla combinati e intonati (vedi assets/rame_elettrico/sounds.json):
 * per metterne di tuoi basta mettere i file .ogg in assets/rame_elettrico/sounds/ e cambiare sounds.json.
 */
public final class ModSounds {
	public static final SoundEvent ZAP = reg("zap");
	public static final SoundEvent ZAP_SMALL = reg("zap_small");
	public static final SoundEvent ZAP_HEAVY = reg("zap_heavy");
	public static final SoundEvent CRACK = reg("crack");
	public static final SoundEvent EMPTY = reg("empty");
	public static final SoundEvent CHARGE_FULL = reg("charge_full");
	public static final SoundEvent SPEAR_RELEASE = reg("spear_release");
	public static final SoundEvent FAST_ON = reg("fast_on");
	public static final SoundEvent FAST_OFF = reg("fast_off");
	public static final SoundEvent TESLA_HUM = reg("tesla_hum");
	public static final SoundEvent TESLA_ARC = reg("tesla_arc");
	public static final SoundEvent TESLA_BURST = reg("tesla_burst");
	public static final SoundEvent BURN = reg("burn");
	public static final SoundEvent INFUSE_START = reg("infuse_start");
	public static final SoundEvent INFUSE_LOOP = reg("infuse_loop");
	public static final SoundEvent INFUSE_DONE = reg("infuse_done");

	private static SoundEvent reg(String name) {
		Identifier id = RameElettrico.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	private ModSounds() {}

	public static void init() {}
}
