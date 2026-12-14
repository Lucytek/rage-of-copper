package it.rameelettrico.client.mixin;

import it.rameelettrico.client.CinematicCamera;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Durante la scena del martello, con la visuale da fuori, niente mano in prima persona. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void rameElettrico$noHand(float partialTick, boolean sleeping, Matrix4f projection, CallbackInfo ci) {
		if (CinematicCamera.active() && CinematicCamera.detached()) ci.cancel();
	}
}