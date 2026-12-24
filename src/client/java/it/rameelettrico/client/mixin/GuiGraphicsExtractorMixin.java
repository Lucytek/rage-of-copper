package it.rameelettrico.client.mixin;

import it.rameelettrico.logic.Charge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Barra blu della carica, sopra la barra verde della durabilità. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@Inject(method = "itemBar", at = @At("TAIL"))
	private void rameElettrico$chargeBar(ItemStack stack, int x, int y, CallbackInfo ci) {
		if (!Charge.isInfused(stack)) return;
		float f = Charge.fraction(stack);
		// come la durabilità: la barra compare solo quando l'arma non è più carica al massimo
		if (f >= 1F) return;
		GuiGraphicsExtractor g = (GuiGraphicsExtractor) (Object) this;
		int w = Math.round(13 * f);
		if (f > 0 && w == 0) w = 1;
		int bx = x + 2, by = y + 11;
		g.fill(RenderPipelines.GUI, bx, by, bx + 13, by + 2, 0xFF000000);
		int color = f >= 0.75F ? 0xFF7FF6FF : f > 0.25F ? 0xFF26BDE8 : 0xFF1F6F9A;
		g.fill(RenderPipelines.GUI, bx, by, bx + w, by + 1, color);
	}
}
