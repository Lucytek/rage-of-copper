package it.rameelettrico.client.mixin;

import it.rameelettrico.client.CinematicCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Durante la scena del martello la telecamera si stacca e gira attorno al giocatore. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow private boolean detached;

	@Shadow protected abstract void setPosition(Vec3 pos);

	@Shadow protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "setup", at = @At("TAIL"))
	private void rameElettrico$cinematic(Level level, Entity entity, boolean detached, boolean mirror, float partialTick, CallbackInfo ci) {
		if (!CinematicCamera.active()) return;
		float[] rot = CinematicCamera.cameraRot();
		this.setRotation(rot[0], rot[1]);
		this.setPosition(CinematicCamera.cameraPos());
		this.detached = CinematicCamera.detached();
	}
}