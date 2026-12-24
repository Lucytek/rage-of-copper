package it.rameelettrico.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Blocco che stai rompendo e quanto è avanti, per le crepe elettriche del piccone. */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
	@Accessor("destroyBlockPos")
	BlockPos rameElettrico$destroyPos();

	@Accessor("destroyProgress")
	float rameElettrico$destroyProgress();
}