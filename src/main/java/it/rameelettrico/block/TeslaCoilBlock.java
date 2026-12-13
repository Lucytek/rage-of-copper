package it.rameelettrico.block;

import com.mojang.serialization.MapCodec;
import it.rameelettrico.item.Infused;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Bobina di Tesla: piano con due perni ad anelli. Tasto destro con un'arma infusa: la appoggia sulla bobina. Tasto destro con un blocco di rame:
 * lo brucia per ricaricare (rame 0%, esposto 30%, corroso 75%, ossidato 100%). A mano vuota: riprendi l'arma.
 */
public class TeslaCoilBlock extends BaseEntityBlock {
	public static final MapCodec<TeslaCoilBlock> CODEC = simpleCodec(TeslaCoilBlock::new);
	/** Anelli accesi su ogni perno (0-9): salgono man mano che l'arma si carica. */
	public static final IntegerProperty RINGS = IntegerProperty.create("rings", 0, 9);
	private static final VoxelShape SHAPE = Shapes.or(
		Block.box(0, 0, 0, 16, 4, 16),
		Block.box(0, 4, 6, 3, 16, 10),
		Block.box(13, 4, 6, 16, 16, 10));

	public TeslaCoilBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(RINGS, 0));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(RINGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TeslaCoilBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		boolean relevant = stack.getItem() instanceof Infused || TeslaCoilBlockEntity.copperLevel(stack) >= 0;
		if (!relevant) return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TeslaCoilBlockEntity be) be.useWith(player, stack);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TeslaCoilBlockEntity be) be.takeWeapon(player);
		return InteractionResult.SUCCESS;
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.TESLA_BE, TeslaCoilBlockEntity::serverTick);
	}
}
