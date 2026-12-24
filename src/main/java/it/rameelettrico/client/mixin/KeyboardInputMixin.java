package it.rameelettrico.client.mixin;

import it.rameelettrico.client.CinematicCamera;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Durante la scena del martello il giocatore resta fermo. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void rameElettrico$freeze(CallbackInfo ci) {
		if (!CinematicCamera.active()) return;
		ClientInput self = (ClientInput) (Object) this;
		self.keyPresses = Input.EMPTY;
		((ClientInputAccessor) self).rameElettrico$setMove(Vec2.ZERO);
	}
}