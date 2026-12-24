package it.rameelettrico.test;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Comanda il gioco da un thread a parte: aspetta i tick, preme i tasti, dà comandi al server e scatta foto. */
final class Regia {
	private final Object clock = new Object();
	private final Input input = new Input();
	private long ticks;

	/** Chiamato dal gioco a ogni tick del client. */
	void tick() {
		Minecraft mc = Minecraft.getInstance();
		mc.options.pauseOnLostFocus = false;
		if (mc.level != null && mc.gui.screen() == null) grabMouse(mc);
		synchronized (clock) {
			ticks++;
			clock.notifyAll();
		}
	}

	/** Lo schermo virtuale non dà mai il fuoco alla finestra, ma senza mouse agganciato il gioco ignora i clic tenuti premuti. */
	private static void grabMouse(Minecraft mc) {
		try {
			var f = MouseHandler.class.getDeclaredField("mouseGrabbed");
			f.setAccessible(true);
			f.setBoolean(mc.mouseHandler, true);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	void waitTick() {
		waitTicks(1);
	}

	void waitTicks(int n) {
		synchronized (clock) {
			long end = ticks + n;
			while (ticks < end) {
				try {
					clock.wait();
				} catch (InterruptedException e) {
					throw new IllegalStateException(e);
				}
			}
		}
	}

	<T> T computeOnClient(Function<Minecraft, T> what) {
		Minecraft mc = Minecraft.getInstance();
		return CompletableFuture.supplyAsync(() -> what.apply(mc), mc).join();
	}

	void runOnClient(Consumer<Minecraft> what) {
		computeOnClient(mc -> {
			what.accept(mc);
			return null;
		});
	}

	void setScreen(Supplier<Screen> screen) {
		runOnClient(mc -> mc.gui.setScreen(screen.get()));
		waitTick();
	}

	void takeScreenshot(String name) {
		CompletableFuture<Void> done = new CompletableFuture<>();
		runOnClient(mc -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> done.complete(null)));
		done.join();
	}

	Input getInput() {
		return input;
	}

	/** Mondo piatto, senza mob, sempre giorno e sereno. */
	Server createFlatWorld() {
		runOnClient(mc -> mc.createWorldOpenFlows().createFreshLevel("prova",
			new LevelSettings("prova", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
			new WorldOptions(1, false, false),
			registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
			new TitleScreen()));
		while (!computeOnClient(mc -> mc.level != null && mc.player != null && mc.gui.screen() == null)) waitTick();
		Server server = new Server();
		for (String rule : new String[] {"advance_time", "advance_weather", "spawn_mobs"}) server.runCommand("gamerule " + rule + " false");
		waitTicks(40);
		return server;
	}

	/** Tasti del gioco. */
	final class Input {
		private KeyMapping key(Function<Options, KeyMapping> which) {
			return which.apply(Minecraft.getInstance().options);
		}

		void pressKey(Function<Options, KeyMapping> which) {
			runOnClient(mc -> KeyMapping.click(key(which).getKey()));
			waitTick();
		}

		void holdKey(Function<Options, KeyMapping> which) {
			runOnClient(mc -> {
				KeyMapping.click(key(which).getKey());
				key(which).setDown(true);
			});
		}

		void releaseKey(Function<Options, KeyMapping> which) {
			runOnClient(mc -> key(which).setDown(false));
		}

		void holdKeyFor(Function<Options, KeyMapping> which, int howLong) {
			holdKey(which);
			waitTicks(howLong);
			releaseKey(which);
		}
	}

	/** Il server del mondo di prova. */
	static final class Server {
		void runOnServer(Consumer<MinecraftServer> what) {
			MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
			CompletableFuture.runAsync(() -> what.accept(server), server).join();
		}

		void runCommand(String command) {
			runOnServer(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
		}
	}
}
