package it.rameelettrico.test;

import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Mod usata solo nelle prove: non finisce nel jar. Registra le prove delle regole; quelle con le foto partono da ProvaClient. */
@Mod(ProvaMod.ID)
public class ProvaMod {
	static final String ID = "rame_elettrico_test";

	public ProvaMod(IEventBus modBus) {
		// solo nel server delle regole: in una partita vera il gioco non sa inviare queste prove al client
		if (Boolean.getBoolean("rame.regole")) modBus.addListener(ProvaMod::register);
	}

	private static void register(RegisterGameTestsEvent event) {
		Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(id("normale"));
		test(event, env, "ricette_al_banco", 20, ProvaRegole::ricetteAlBanco);
		test(event, env, "ricette_nel_libro", 20, ProvaRegole::ricetteNelLibro);
		test(event, env, "shift_clic", 20, ProvaRegole::shiftClicRiempieLaFila);
		test(event, env, "risultato", 200, ProvaRegole::risultatoComeCraftingTable);
		test(event, env, "nove_infusioni", 200, ProvaRegole::noveInfusioni);
		test(event, env, "piccone", 40, ProvaRegole::piccone);
		test(event, env, "messaggi_tradotti", 20, ProvaRegole::messaggiTradotti);
		test(event, env, "scossa_in_acqua", 20, ProvaRegole::scossaInAcqua);
	}

	private static void test(RegisterGameTestsEvent event, Holder<TestEnvironmentDefinition<?>> env, String name, int ticks, Consumer<GameTestHelper> body) {
		event.registerTest(id(name), new Prova(new TestData<>(env, id("vuota"), ticks, 0, true, Rotation.NONE, false, 1, 1, false, 2), body));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	/** Prova scritta direttamente in Java. */
	private static final class Prova extends GameTestInstance {
		private final Consumer<GameTestHelper> body;

		Prova(TestData<Holder<TestEnvironmentDefinition<?>>> info, Consumer<GameTestHelper> body) {
			super(info);
			this.body = body;
		}

		@Override
		public void run(GameTestHelper helper) {
			body.accept(helper);
		}

		@Override
		public MapCodec<? extends GameTestInstance> codec() {
			return MapCodec.unit(this);
		}

		@Override
		protected MutableComponent typeDescription() {
			return Component.literal("Rage of Copper");
		}
	}
}
