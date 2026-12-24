package it.rameelettrico.logic;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Piccolo programmatore di azioni ritardate (in tick di server), per fulmini in sequenza e animazioni. */
public final class Sched {
	private record Task(int[] left, Runnable run) {}

	private static final List<Task> TASKS = new ArrayList<>();
	private static final List<Task> ADD = new ArrayList<>();

	private Sched() {}

	public static void init() {
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
			TASKS.addAll(ADD);
			ADD.clear();
			TASKS.removeIf(t -> {
				if (--t.left[0] > 0) return false;
				try {
					t.run.run();
				} catch (RuntimeException e) {
					// un effetto andato storto non deve far cadere il server
				}
				return true;
			});
		});
		NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
			TASKS.clear();
			ADD.clear();
		});
	}

	public static void later(int ticks, Runnable run) {
		if (ticks <= 0) {
			run.run();
			return;
		}
		ADD.add(new Task(new int[] {ticks}, run));
	}

	/** Esegue {@code run} {@code times} volte, ogni {@code every} tick, passando l'indice. */
	public static void repeat(int times, int every, java.util.function.IntConsumer run) {
		for (int i = 0; i < times; i++) {
			final int k = i;
			later(i * every, () -> run.accept(k));
		}
	}
}
