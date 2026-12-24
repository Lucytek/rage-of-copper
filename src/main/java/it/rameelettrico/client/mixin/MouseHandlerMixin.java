package it.rameelettrico.client.mixin;

import it.rameelettrico.client.CinematicCamera;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Durante la scena del martello il mouse non gira la visuale. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
	private void rameElettrico$noTurn(double d, CallbackInfo ci) {
		if (CinematicCamera.active()) ci.cancel();
	}
}