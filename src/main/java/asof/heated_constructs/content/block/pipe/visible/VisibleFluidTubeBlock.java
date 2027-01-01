package asof.heated_constructs.content.block.pipe.visible;

import asof.heated_constructs.content.block.conductive.TubePillarBlock;
import asof.heated_constructs.content.block.pipe.PipeJunctionBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import org.jetbrains.annotations.Nullable;

public class VisibleFluidTubeBlock extends TubePillarBlock implements EntityBlock {
    public static final BooleanProperty NEGATIVE = BooleanProperty.create("negative");
    public static final BooleanProperty POSITIVE = BooleanProperty.create("positive");

    public VisibleFluidTubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(NEGATIVE, false).setValue(POSITIVE, false));
    }

    private static BlockState connect(
            BlockState state,
            Direction direction,
            BlockState neighbor
    ) {
        BooleanProperty end = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? POSITIVE : NEGATIVE;
        return state.setValue(end, PipeJunctionBlock.connects(neighbor, direction));
    }

    public static boolean isAligned(
            BlockState state,
            Direction.Axis axis
    ) {
        return state.getBlock() instanceof VisibleFluidTubeBlock && state.getValue(AXIS) == axis;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NEGATIVE, POSITIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
            Direction d = Direction.fromAxisAndDirection(state.getValue(AXIS), sign);
            state = connect(state, d, context.getLevel().getBlockState(context.getClickedPos().relative(d)));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighbor,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        return direction.getAxis() == state.getValue(AXIS) ? connect(state, direction, neighbor) : state;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(
            BlockPos blockPos,
            BlockState blockState
    ) {
        return new VisibleFluidTubeBlockEntity(blockPos, blockState);
    }
}
