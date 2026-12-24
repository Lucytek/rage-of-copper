package it.rameelettrico.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Arrivati al menu principale fa partire la prova in gioco, poi chiude il gioco. */
@Mod(value = ProvaMod.ID, dist = Dist.CLIENT)
public class ProvaClient {
	private final Regia regia = new Regia();
	private boolean started;

	public ProvaClient() {
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
			regia.tick();
			if (started || !(Minecraft.getInstance().gui.screen() instanceof TitleScreen)) return;
			started = true;
			new Thread(this::run, "Prova in gioco").start();
		});
	}

	private void run() {
		int exit = 0;
		try {
			ProvaInGioco.run(regia);
			System.out.println("[PROVA] finita");
		} catch (Throwable e) {
			e.printStackTrace();
			exit = 1;
		}
		// niente chiusura normale: il mondo di prova si butta
		Runtime.getRuntime().halt(exit);
	}
}
