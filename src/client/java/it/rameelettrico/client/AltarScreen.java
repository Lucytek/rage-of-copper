package it.rameelettrico.client;

import it.rameelettrico.block.AltarBlockEntity;
import it.rameelettrico.block.AltarMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Finestra dell'altare ossidato, disegnata a mano nei toni del rame ossidato.
 * Quello che manca per l'infusione è scritto dentro la finestra, una riga per cosa.
 */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
	private static final int BG = 0xFF2E5E57, BG_DARK = 0xFF1C3F3A, EDGE = 0xFF6FB7A8, SLOT = 0xFF14302C, SLOT_EDGE = 0xFF3F8276;
	private static final int INFO_Y = 74;
	private Button infuse;

	public AltarScreen(AltarMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		imageWidth = 176;
		imageHeight = AltarMenu.INV_Y + 82;
		inventoryLabelY = AltarMenu.INV_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		infuse = addRenderableWidget(Button.builder(Component.literal("Infondi"), b -> {
			if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
		}).bounds(leftPos + 102, topPos + 32, 64, 20).build());
	}

	private List<String> missing() {
		if (!(menu.container() instanceof SimpleContainer c) || minecraft == null) return List.of();
		return AltarBlockEntity.missing(c, minecraft.player);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (infuse != null) infuse.active = !menu.busy() && missing().isEmpty();
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		renderTooltip(g, mx, my);
	}

	@Override
	protected void renderBg(GuiGraphics g, float delta, int mx, int my) {
		int x = leftPos, y = topPos;
		g.fill(x, y, x + imageWidth, y + imageHeight, EDGE);
		g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, BG);
		g.fill(x + 4, y + INFO_Y - 3, x + imageWidth - 4, y + inventoryLabelY - 3, BG_DARK);
		for (Slot s : menu.slots) {
			int sx = x + s.x - 1, sy = y + s.y - 1;
			boolean grid = s.index < 9;
			int edge = grid && s.index < 3 ? 0xFF4FC9B5 : grid && s.index == AltarBlockEntity.CENTER ? 0xFF7FF6FF : grid ? 0xFFD9733F : SLOT_EDGE;
			g.fill(sx, sy, sx + 18, sy + 18, edge);
			g.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT);
		}
		// barra di avanzamento dell'infusione
		int bx = x + 102, by = y + 58, bw = 64;
		g.fill(bx, by, bx + bw, by + 6, 0xFF0B1F1C);
		int p = Math.round(bw * menu.progress());
		if (p > 0) g.fill(bx, by, bx + p, by + 6, (System.currentTimeMillis() / 90) % 2 == 0 ? 0xFF7FF6FF : 0xFFFFFFFF);
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, title, titleLabelX, titleLabelY, 0xFFE6FBF7, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFBFE8DF, false);
		boolean enough = minecraft != null && minecraft.player != null
			&& (minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= AltarBlockEntity.LEVELS);
		g.drawString(font, AltarBlockEntity.LEVELS + " livelli", 102, 20, enough ? 0xFF80FF20 : 0xFFFF8080, false);

		int ly = INFO_Y;
		if (menu.busy()) {
			g.drawString(font, "Infusione in corso...", 8, ly, 0xFF7FF6FF, false);
			return;
		}
		List<String> m = missing();
		if (m.isEmpty()) {
			g.drawString(font, "Tutto pronto: premi Infondi", 8, ly, 0xFF80FF20, false);
			return;
		}
		for (String s : m) {
			g.drawString(font, "Manca: " + s, 8, ly, 0xFFFFB0A0, false);
			ly += 10;
		}
	}
}
