package asof.heated_constructs.content.block.conductive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

// import net.minecraft.world.item.context.BlockPlaceContext;
// import net.minecraft.world.level.LevelAccessor;
// import net.minecraft.world.level.block.SimpleWaterloggedBlock;
// import net.minecraft.world.level.block.state.properties.BooleanProperty;
// import net.minecraft.world.level.material.FluidState;
// import net.minecraft.world.level.material.Fluids;

@ParametersAreNonnullByDefault
public class TubePillarBlock extends RotatedPillarBlock /* implements SimpleWaterloggedBlock */ {

    /*
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape X_SHAPE = Block.box(0, 4, 4, 16, 12, 12);
    private static final VoxelShape Y_SHAPE = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape Z_SHAPE = Block.box(4, 4, 0, 12, 12, 16);
    */

    public TubePillarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.AXIS, Direction.Axis.X));

        /*
        registerDefaultState(defaultBlockState()
                .setValue(WATERLOGGED, false));
        */
    }

    @Override
    protected @NotNull VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        return switch (state.getValue(AXIS)) {
            case X -> Block.box(0, 4, 4, 16, 12, 12);
            case Y -> Block.box(4, 0, 4, 12, 16, 12);
            case Z -> Block.box(4, 4, 0, 12, 12, 16);
        };

        /*
        // Replace the original switch with this cached implementation.
        return switch (state.getValue(AXIS)) {
            case X -> X_SHAPE;
            case Y -> Y_SHAPE;
            case Z -> Z_SHAPE;
        };
        */
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);

        // builder.add(WATERLOGGED);
    }

    /*
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());

        return defaultBlockState()
                .setValue(AXIS, context.getClickedFace().getAxis())
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    protected @NotNull FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Override
    protected @NotNull BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
    */
}
