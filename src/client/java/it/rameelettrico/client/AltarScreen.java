package it.rameelettrico.client;

import it.rameelettrico.block.AltarBlockEntity;
import it.rameelettrico.block.AltarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Finestra dell'altare ossidato: la crafting table del gioco, con la freccia che si riempie durante l'infusione. */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
	private static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");
	private static final int ARROW_X = 89, ARROW_Y = 34, ARROW_W = 24, ARROW_H = 16;
	private static final int RED = 0xFFB02020;

	public AltarScreen(AltarMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		titleLabelX = 29;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		renderTooltip(g, mx, my);
	}

	@Override
	protected void renderBg(GuiGraphics g, float delta, int mx, int my) {
		g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0F, 0F, imageWidth, imageHeight, 256, 256);
		int done = Math.round(ARROW_W * menu.progress());
		if (done > 0) g.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, ARROW_W, ARROW_H, 0, 0, leftPos + ARROW_X, topPos + ARROW_Y, done, ARROW_H);
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		super.renderLabels(g, mx, my);
		// unico avviso: ricetta giusta ma esperienza insufficiente, altrimenti il clic sembrerebbe rotto
		if (menu.busy() || !AltarBlockEntity.recipeComplete(menu.container()) || AltarBlockEntity.enoughLevels(minecraft.player)) return;
		Component text = Component.translatable("gui.rame_elettrico.altar.levels", AltarBlockEntity.LEVELS);
		g.drawString(font, text, imageWidth - 8 - font.width(text), inventoryLabelY, RED, false);
	}
}
