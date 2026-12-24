package it.rameelettrico.logic;

import it.rameelettrico.ModComponents;
import it.rameelettrico.ModSounds;
import it.rameelettrico.RameElettrico;
import it.rameelettrico.item.Infused;
import it.rameelettrico.item.InfusedPickaxeItem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;

/**
 * Piccone infuso:
 * <ul>
 * <li>pietra e minerali (anche del Nether) alzano la velocità fino a +50% dopo 10 blocchi;</li>
 * <li>8 secondi senza minare azzerano il boost;</li>
 * <li>ogni 5 blocchi costa 1 carica (1,7 l'oro) e 1 lingotto;</li>
 * <li>sui minerali 1 su 3 di triplicare il drop, non si somma a Fortuna;</li>
 * <li>al boost massimo entra in modalità veloce: musichetta, fulmini sul blocco, scintille nelle crepe (lato client).</li>
 * </ul>
 */
public final class Mining {
	public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, RameElettrico.id("ores"));
	private static final int STREAK_MAX = 10;
	private static final int IDLE_TICKS = 160;

	private static final class Data {
		int streak;
		int count;
		long last;
		boolean fast;
	}

	private static final Map<UUID, Data> DATA = new HashMap<>();

	private Mining() {}

	public static void init() {
		// l'evento arriva prima della rottura: si aspetta la fine del tick e si controlla che il blocco sia sparito davvero
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BreakBlockEvent event) -> {
			if (!(event.getLevel() instanceof ServerLevel level)) return;
			Player player = event.getPlayer();
			ItemStack tool = player.getMainHandItem();
			if (!(tool.getItem() instanceof InfusedPickaxeItem) || Charge.get(tool) <= 0) return;
			BlockPos pos = event.getPos().immutable();
			BlockState state = event.getState();
			BlockEntity blockEntity = level.getBlockEntity(pos);
			Sched.later(1, () -> {
				if (!level.getBlockState(pos).is(state.getBlock())) mined(level, player, tool, pos, state, blockEntity);
			});
		});
	}

	/** Un blocco rotto col piccone: serie, costi, drop triplo e modalità veloce. */
	private static void mined(ServerLevel sl, Player player, ItemStack tool, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
		Data d = DATA.computeIfAbsent(player.getUUID(), k -> new Data());
		Vec3 c = Vec3.atCenterOf(pos);

		if (Copper.count(player) <= 0) {
			if (d.streak > 0 || d.fast) stop(sl, player, tool, d, "message.rame_elettrico.mining.no_copper");
			return;
		}
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return;

		d.streak++;
		d.count++;
		d.last = sl.getGameTime();
		if (d.count % 5 == 0) {
			Copper.take(player, 1);
			Charge.drainHits(tool, 1);
		}
		tool.set(ModComponents.MINING_BOOST, 0.5F * Math.min(1F, d.streak / (float) STREAK_MAX));

		// drop triplo sui minerali: 1 su 3, solo senza Fortuna
		if (state.is(ORES) && !hasFortune(sl, tool) && sl.getRandom().nextInt(3) == 0) {
			List<ItemStack> drops = Block.getDrops(state, sl, pos, blockEntity, player, tool);
			for (int i = 0; i < 2; i++) for (ItemStack s : drops) Block.popResource(sl, pos, s.copy());
			Effects.strike(sl, c, 3.5);
			Effects.sound(sl, c, ModSounds.ZAP, 0.9F, 1.3F);
			HitLogic.actionbar(player, Component.translatable("message.rame_elettrico.mining.triple").withStyle(ChatFormatting.AQUA));
		}

		if (d.fast) {
			// ogni blocco rotto in modalità veloce: un fulmine sul blocco
			Effects.strike(sl, c, 3.0);
			Effects.sound(sl, c, ModSounds.ZAP_SMALL, 0.6F, 1.4F);
		} else if (d.streak >= STREAK_MAX) {
			start(sl, player, c, d);
		}
	}

	private static boolean hasFortune(ServerLevel level, ItemStack tool) {
		return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FORTUNE)
			.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, tool) > 0).orElse(false);
	}

	private static void start(ServerLevel level, Player player, Vec3 block, Data d) {
		d.fast = true;
		Effects.sound(level, player, ModSounds.FAST_ON, 1.0F, 1.0F);
		jingle(level, player, new float[] {0.5F, 0.63F, 0.75F, 1.0F, 1.26F, 1.5F, 2.0F}, 2);
		for (int i = 0; i < 3; i++) Sched.later(i * 3, () -> Effects.strike(level, block, 4.0));
		Effects.ring(level, player.position(), 2.5);
		HitLogic.actionbar(player, Component.translatable("message.rame_elettrico.mining.fast_on").withStyle(ChatFormatting.AQUA));
	}

	private static void stop(ServerLevel level, Player player, ItemStack tool, Data d, String why) {
		boolean wasFast = d.fast;
		d.streak = 0;
		d.fast = false;
		tool.set(ModComponents.MINING_BOOST, 0F);
		if (wasFast) {
			Effects.sound(level, player, ModSounds.FAST_OFF, 0.9F, 1.0F);
			jingle(level, player, new float[] {2.0F, 1.5F, 1.12F, 0.84F, 0.6F}, 2);
		}
		if (why != null) HitLogic.actionbar(player, Component.translatable(why).withStyle(ChatFormatting.GRAY));
	}

	/** Musichetta: note di un blocco musicale in sequenza. */
	private static void jingle(ServerLevel level, Player player, float[] pitches, int every) {
		for (int i = 0; i < pitches.length; i++) {
			float p = pitches[i];
			Sched.later(i * every, () -> {
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.8F, p);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.35F, p);
			});
		}
	}

	/** Chiamato ogni tick dal piccone nell'inventario: azzera il boost dopo 8 secondi senza minare. */
	public static void tickPickaxe(ItemStack stack, ServerLevel level, Entity entity) {
		if (!(entity instanceof Player player) || !(stack.getItem() instanceof Infused)) return;
		Data d = DATA.get(player.getUUID());
		if (d == null) {
			if (stack.getOrDefault(ModComponents.MINING_BOOST, 0F) > 0) stack.set(ModComponents.MINING_BOOST, 0F);
			return;
		}
		if (d.streak > 0 && level.getGameTime() - d.last > IDLE_TICKS) {
			stop(level, player, stack, d, d.fast ? "message.rame_elettrico.mining.fast_off" : null);
		} else if (d.streak == 0 && stack.getOrDefault(ModComponents.MINING_BOOST, 0F) > 0) {
			stack.set(ModComponents.MINING_BOOST, 0F);
		}
	}

	public static boolean isFast(Player player) {
		Data d = DATA.get(player.getUUID());
		return d != null && d.fast;
	}
}
