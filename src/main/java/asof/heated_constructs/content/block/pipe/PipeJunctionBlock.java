package asof.heated_constructs.content.block.pipe;

import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import asof.heated_constructs.network.fluid.connection.FluidNetworkBlob;
import asof.heated_constructs.network.fluid.connection.FluidNetworkTarget;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Map;

/** Six-way connector whose adjacent junctions form a single node in the fluid graph. */
@ParametersAreNonnullByDefault
public class PipeJunctionBlock extends Block implements FluidNetworkBlob {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    public static final Map<Direction, BooleanProperty> CONNECTIONS =
            Map.of(
                    Direction.NORTH, NORTH,
                    Direction.SOUTH, SOUTH,
                    Direction.EAST, EAST,
                    Direction.WEST, WEST,
                    Direction.UP, UP,
                    Direction.DOWN, DOWN);

    private static VoxelShape boxForFace(Direction direction) {
        return switch (direction) {
            case DOWN -> box(2, 0, 2, 14, 2, 14);
            case UP -> box(2, 14, 2, 14, 16, 14);
            case WEST -> box(0, 2, 2, 2, 14, 14);
            case EAST -> box(14, 2, 2, 16, 14, 14);
            case SOUTH -> box(2, 2, 14, 14, 14, 16);
            case NORTH -> box(2, 2, 0, 14, 14, 2);
        };
    }
    // The junction texture leaves a 2x2 notch at each corner.
    private static final VoxelShape BODY =
            Shapes.or(box(2, 2, 2, 14, 14, 14));

    public PipeJunctionBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();
        for (BooleanProperty connection : CONNECTIONS.values()) {
            state = state.setValue(connection, false);
        }
        registerDefaultState(state);
    }

    public static boolean connects(
            BlockState neighbor,
            Direction direction
    ) {
        Block block = neighbor.getBlock();
        return block instanceof PipeJunctionBlock
                || block instanceof PipeworksBlock
                || VisibleFluidTubeBlock.isAligned(neighbor, direction.getAxis())
                || (block instanceof FluidNetworkTarget target
                        && target.acceptsConnection(neighbor, direction.getOpposite()));
    }

    @Override
    protected VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        VoxelShape base = BODY;
        for (Direction value : Direction.values()) {
            if(state.getValue(CONNECTIONS.get(value))){
                base = Shapes.or(base,boxForFace(value));
            }
        }

        return base;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet()) {
            Direction direction = entry.getKey();
            BlockState neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            state = state.setValue(entry.getValue(), connects(neighbor, direction));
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
        return state.setValue(CONNECTIONS.get(direction), connects(neighbor, direction));
    }
}
