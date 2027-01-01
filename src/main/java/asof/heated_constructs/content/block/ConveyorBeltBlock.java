package asof.heated_constructs.content.block;

import asof.heated_constructs.registry.ModBlockEntities;
import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.util.Utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ConveyorBeltBlock extends Block implements EntityBlock {
    // Relative to the output, bits 1, 2 and 4 mark left, right and rear inputs.
    public static final IntegerProperty INPUTS = IntegerProperty.create("inputs", 0, 7);
    private static final VoxelShape[] SHAPES = new VoxelShape[32];

    public ConveyorBeltBlock(Properties properties) {
        super(properties.noOcclusion());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int mask = 0; mask < 8; mask++) {
                VoxelShape shape = Shapes.or(box(4, 0, 4, 12, 10, 12), arm(direction));
                if ((mask & 1) != 0) {
                    shape = Shapes.or(shape, arm(direction.getCounterClockWise()));
                }
                if ((mask & 2) != 0) {
                    shape = Shapes.or(shape, arm(direction.getClockWise()));
                }
                if (mask == 0 || (mask & 4) != 0) {
                    shape = Shapes.or(shape, arm(direction.getOpposite()));
                }
                SHAPES[direction.get2DDataValue() * 8 + mask] = shape;
            }
        }
    }

    private static VoxelShape arm(Direction direction) {
        return box(
                direction == Direction.WEST ? 0 : 3,
                10,
                direction == Direction.NORTH ? 0 : 3,
                direction == Direction.EAST ? 16 : 13,
                13,
                direction == Direction.SOUTH ? 16 : 13);
    }

    @Override
    protected VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos blockPosition,
            CollisionContext context
    ) {
        return SHAPES[
                state.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue() * 8
                        + state.getValue(INPUTS)];
    }

    private BlockState connect(
            BlockState state,
            Direction side,
            BlockState neighborState
    ) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (!side.getAxis().isHorizontal() || side == facing) {
            return state;
        }
        int bit = side == facing.getOpposite() ? 4 : side == facing.getClockWise() ? 2 : 1;
        boolean feeds =
                (neighborState.is(this)
                                && neighborState.getValue(BlockStateProperties.HORIZONTAL_FACING)
                                        == side.getOpposite())
                        || neighborState.is(ModBlocks.SCARMETAL_SAW.get())
                        || neighborState.is(ModBlocks.SHUNT_DEPOT.get())
                        || neighborState.is(ModBlocks.MIXER.get())
                        || neighborState.is(ModBlocks.COAL_GENERATOR.get())
                        || neighborState.is(ModBlocks.BLAST_ALLOY_FORGE.get());
        int mask = state.getValue(INPUTS);
        return state.setValue(INPUTS, feeds ? mask | bit : mask & ~bit);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction side,
            BlockState neighborState,
            LevelAccessor level,
            BlockPos blockPosition,
            BlockPos neighborPos
    ) {
        return connect(state, side, neighborState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, INPUTS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state =
                defaultBlockState()
                        .setValue(
                                BlockStateProperties.HORIZONTAL_FACING,
                                context.getHorizontalDirection());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = connect(state, side, context.getLevel().getBlockState(context.getClickedPos().relative(side)));
        }
        return state;
    }

    @Override
    public BlockEntity newBlockEntity(
            BlockPos blockPosition,
            BlockState state
    ) {
        return new ConveyorBeltBlockEntity(blockPosition, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> type
    ) {
        return level.isClientSide
                ? null
                : Utils.createTickerHelper(
                        type, ModBlockEntities.BELT.get(), ConveyorBeltBlockEntity::tick);
    }

    @Override
    public void stepOn(
            Level level,
            BlockPos blockPosition,
            BlockState state,
            Entity entity
    ) {
        if (!level.isClientSide
                && entity instanceof ItemEntity drop
                && drop.isAlive()
                && level.getBlockEntity(blockPosition) instanceof ConveyorBeltBlockEntity belt
                && belt.stack().isEmpty()) {
            belt.accept(drop.getItem().copy(), belt.facing());
            drop.discard();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack item,
            BlockState state,
            Level level,
            BlockPos blockPosition,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (player.isShiftKeyDown()
                || !(level.getBlockEntity(blockPosition) instanceof ConveyorBeltBlockEntity belt)
                || item.isEmpty() == belt.stack().isEmpty()
                || item.is(this.asItem())) {
            return super.useItemOn(item, state, level, blockPosition, player, hand, hitResult);
        }

        if (!level.isClientSide) {
            if (item.isEmpty()) {
                player.setItemInHand(hand, belt.inventory.extractItem(0, Integer.MAX_VALUE, false));
            } else {
                belt.accept(item.copy(), belt.facing());
                if (!player.isCreative()) {
                    item.shrink(item.getCount());
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(
            BlockState state,
            Level level,
            BlockPos blockPosition,
            BlockState newState,
            boolean movedByPiston
    ) {
        if (!level.isClientSide
                && !newState.is(this)
                && level.getBlockEntity(blockPosition) instanceof ConveyorBeltBlockEntity belt) {
            Containers.dropItemStack(
                    level,
                    blockPosition.getX(),
                    blockPosition.getY(),
                    blockPosition.getZ(),
                    belt.stack());
        }
        super.onRemove(state, level, blockPosition, newState, movedByPiston);
    }
}
