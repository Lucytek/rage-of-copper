package it.rameelettrico.world;

import it.rameelettrico.block.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Altare ossidato e bobina di Tesla nelle Trial Chambers, i dungeon di rame del gioco: non sempre, ma possono capitare.
 * Ogni struttura tira a sorte (sempre uguale per lo stesso mondo): l'altare nel 35% dei casi, la bobina nel 35%,
 * ognuno in una stanza scelta a caso, su un punto di pavimento libero con spazio sopra.
 */
public final class TrialChamberMachines {
	public static float ALTAR_CHANCE = 0.35F;
	public static float COIL_CHANCE = 0.35F;
	/** Solo per la prova automatica: scrive nel log cosa succede. */
	public static boolean DEBUG = false;

	private static final java.util.regex.Pattern ROOM = java.util.regex.Pattern.compile("trial_chambers/chamber/[a-z0-9_]+\\]");

	private TrialChamberMachines() {}

	public static void place(StructureStart start, WorldGenLevel level, BoundingBox chunkBox) {
		if (!start.isValid()) return;
		var key = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getResourceKey(start.getStructure());

		if (key.isEmpty() || !key.get().equals(BuiltinStructures.TRIAL_CHAMBERS)) return;
		List<StructurePiece> rooms = new ArrayList<>();
		for (StructurePiece p : start.getPieces()) {
			if (p instanceof PoolElementStructurePiece pe) {
				String n = pe.getElement().toString();
				// solo le stanze vere (trial_chambers/chamber/<nome>), non i pezzi appesi o gli accessori
				if (ROOM.matcher(n).find() && !n.contains("entrance_cap")) rooms.add(p);
			}
		}
		if (DEBUG) {
			StringBuilder sb = new StringBuilder();
			for (StructurePiece p : rooms) if (sb.length() < 600) sb.append(((PoolElementStructurePiece) p).getElement()).append(" | ");
			if (chunkBox.minX() == 288 && chunkBox.minZ() == 288) System.out.println("[PROVA] trial pezzi=" + start.getPieces().size() + " stanze=" + rooms.size() + " -> " + sb);
		}
		if (rooms.isEmpty()) return;
		Random r = new Random(level.getSeed() ^ start.getChunkPos().toLong() * 0x9E3779B97F4A7C15L ^ 0x52414745L);
		boolean altar = r.nextFloat() < ALTAR_CHANCE;
		boolean coil = r.nextFloat() < COIL_CHANCE;
		StructurePiece altarRoom = rooms.get(r.nextInt(rooms.size()));
		StructurePiece coilRoom = rooms.get(r.nextInt(rooms.size()));
		long spotSeed = r.nextLong();
		if (altar) put(level, chunkBox, altarRoom, ModBlocks.ALTAR.defaultBlockState(), spotSeed);
		if (coil) put(level, chunkBox, coilRoom, ModBlocks.TESLA_COIL.defaultBlockState(), spotSeed ^ 0x1234567L);
	}

	/** Mette la macchina solo nel chunk che contiene il centro della stanza, così ogni struttura la riceve una volta sola. */
	private static void put(WorldGenLevel level, BoundingBox chunkBox, StructurePiece room, BlockState state, long seed) {
		BoundingBox rb = room.getBoundingBox();
		BlockPos centre = rb.getCenter();
		if (!chunkBox.isInside(new BlockPos(centre.getX(), chunkBox.minY(), centre.getZ()))) return;
		List<BlockPos> spots = new ArrayList<>();
		int x0 = Math.max(rb.minX() + 1, chunkBox.minX()), x1 = Math.min(rb.maxX() - 1, chunkBox.maxX());
		int z0 = Math.max(rb.minZ() + 1, chunkBox.minZ()), z1 = Math.min(rb.maxZ() - 1, chunkBox.maxZ());
		for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = rb.minY() + 1; y < rb.maxY() - 2; y++) {
			BlockPos p = new BlockPos(x, y, z);
			if (free(level, p) && free(level, p.above()) && free(level, p.above(2))
				&& level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && roomAround(level, p)) {
				spots.add(p);
				break;
			}
		}
		if (DEBUG) System.out.println("[PROVA] trial stanza " + rb + " punti liberi=" + spots.size());
		if (spots.isEmpty()) return;
		BlockPos at = spots.get(new Random(seed).nextInt(spots.size()));
		level.setBlock(at, state, Block.UPDATE_CLIENTS);
		level.setBlock(at.above(), ModBlocks.MACHINE_TOP.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	private static boolean free(WorldGenLevel level, BlockPos p) {
		BlockState s = level.getBlockState(p);
		return s.isAir();
	}

	/** Non contro un muro o in una porta: spazio libero tutto attorno. */
	private static boolean roomAround(WorldGenLevel level, BlockPos p) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (!free(level, p.relative(d)) || !free(level, p.relative(d).above())) return false;
			if (!level.getBlockState(p.relative(d).below()).isFaceSturdy(level, p.relative(d).below(), Direction.UP)) return false;
		}
		return true;
	}
}