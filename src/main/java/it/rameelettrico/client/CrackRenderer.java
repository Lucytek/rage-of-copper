package it.rameelettrico.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.rameelettrico.ModComponents;
import it.rameelettrico.RameElettrico;
import it.rameelettrico.client.mixin.MultiPlayerGameModeAccessor;
import it.rameelettrico.item.InfusedPickaxeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Modalità veloce del piccone: le crepe del blocco che stai rompendo sono azzurre, del colore dei fulmini.
 * Sono le stesse 10 crepe del gioco, disegnate pixel per pixel in azzurro sopra quelle nere; il resto del blocco non cambia.
 */
public final class CrackRenderer {
	private static final Identifier[] TEX = new Identifier[10];
	static {
		for (int i = 0; i < 10; i++) TEX[i] = RameElettrico.id("textures/misc/glow_crack_" + i + ".png");
	}

	private CrackRenderer() {}

	public static void render(SubmitCustomGeometryEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gameMode == null || !mc.gameMode.isDestroying()) return;
		ItemStack st = mc.player.getMainHandItem();
		if (!(st.getItem() instanceof InfusedPickaxeItem) || st.getOrDefault(ModComponents.MINING_BOOST, 0F) < 0.5F) return;
		MultiPlayerGameModeAccessor gm = (MultiPlayerGameModeAccessor) mc.gameMode;
		BlockPos pos = gm.rameElettrico$destroyPos();
		float prog = gm.rameElettrico$destroyProgress();
		if (prog <= 0) return;
		int stage = Math.min(9, (int) (prog * 10));
		Vec3 cam = mc.gameRenderer.mainCamera().position();
		float r = 1F, g = 1F, b = 1F;
		PoseStack ps = event.getPoseStack();
		ps.pushPose();
		ps.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
		event.getSubmitNodeCollector().submitCustomGeometry(ps, RenderTypes.entityTranslucentEmissive(TEX[stage]), (pose, vc) -> {
			for (Direction d : Direction.values()) face(pose, vc, d, r, g, b);
		});
		ps.popPose();
	}

	private static void face(PoseStack.Pose pose, VertexConsumer vc, Direction d, float r, float g, float b) {
		float e = 0.003F, lo = -e, hi = 1 + e;
		float[][] q = switch (d) {
			case DOWN -> new float[][] {{0, lo, 0}, {1, lo, 0}, {1, lo, 1}, {0, lo, 1}};
			case UP -> new float[][] {{0, hi, 1}, {1, hi, 1}, {1, hi, 0}, {0, hi, 0}};
			case NORTH -> new float[][] {{1, 1, lo}, {1, 0, lo}, {0, 0, lo}, {0, 1, lo}};
			case SOUTH -> new float[][] {{0, 1, hi}, {0, 0, hi}, {1, 0, hi}, {1, 1, hi}};
			case WEST -> new float[][] {{lo, 1, 0}, {lo, 0, 0}, {lo, 0, 1}, {lo, 1, 1}};
			case EAST -> new float[][] {{hi, 1, 1}, {hi, 0, 1}, {hi, 0, 0}, {hi, 1, 0}};
		};
		float[][] uv = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
		for (int i = 0; i < 4; i++) {
			vc.addVertex(pose, q[i][0], q[i][1], q[i][2]).setColor(r, g, b, 1F).setUv(uv[i][0], uv[i][1])
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, d.getStepX(), d.getStepY(), d.getStepZ());
		}
	}
}