package it.rameelettrico.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Parte alta invisibile di bobina e altare: i perni e le aste escono dal blocco, quindi lo spazio sopra resta occupato
 * e nessun blocco ci si può compenetrare. Si comporta come la macchina sotto (tasto destro, rottura, scelta col tasto centrale).
 */
public class MachineTopBlock extends Block {
	private static final VoxelShape TESLA = Shapes.or(Block.box(0.5, 0, 6.5, 2.5, 10, 9.5), Block.box(13.5, 0, 6.5, 15.5, 10, 9.5));
	private static final VoxelShape ALTAR = Shapes.or(Block.box(0, 0, 0, 2, 6, 2), Block.box(14, 0, 0, 16, 6, 2),
		Block.box(0, 0, 14, 2, 6, 16), Block.box(14, 0, 14, 16, 6, 16));

	public MachineTopBlock(Properties properties) {
		super(properties);
	}

	static boolean isMachine(BlockState s) {
		return s.is(ModBlocks.TESLA_COIL) || s.is(ModBlocks.ALTAR);
	}

	/** Mette la parte alta sopra la macchina se lo spazio è libero (anche per macchine piazzate prima di questa versione). */
	public static void ensure(Level level, BlockPos machine) {
		BlockPos up = machine.above();
		BlockState s = level.getBlockState(up);
		if (!s.is(ModBlocks.MACHINE_TOP) && s.canBeReplaced()) level.setBlock(up, ModBlocks.MACHINE_TOP.defaultBlockState(), Block.UPDATE_ALL);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		BlockState below = level.getBlockState(pos.below());
		if (below.is(ModBlocks.TESLA_COIL)) return TESLA;
		if (below.is(ModBlocks.ALTAR)) return ALTAR;
		return Shapes.empty();
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
		BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (dir == Direction.DOWN && !isMachine(neighbor)) return Blocks.AIR.defaultBlockState();
		return state;
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		BlockPos below = pos.below();
		if (!level.isClientSide() && isMachine(level.getBlockState(below))) {
			if (player.isCreative()) level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			else level.destroyBlock(below, true, player);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		BlockPos below = pos.below();
		BlockState m = level.getBlockState(below);
		if (!isMachine(m)) return InteractionResult.PASS;
		return m.useItemOn(stack, level, player, hand, hit.withPosition(below));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		BlockPos below = pos.below();
		BlockState m = level.getBlockState(below);
		if (!isMachine(m)) return InteractionResult.PASS;
		return m.useWithoutItem(level, player, hit.withPosition(below));
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		BlockState m = level.getBlockState(pos.below());
		return isMachine(m) ? new ItemStack(m.getBlock()) : ItemStack.EMPTY;
	}
}
