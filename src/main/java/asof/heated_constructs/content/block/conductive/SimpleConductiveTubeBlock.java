package asof.heated_constructs.content.block.conductive;

import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.network.heat.HeatLevel;
import asof.heated_constructs.network.heat.connection.HeatConductingBlock;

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

@ParametersAreNonnullByDefault
public class SimpleConductiveTubeBlock extends RotatedPillarBlock implements HeatConductingBlock {

    // Future replacement class declaration:
    // public class SimpleConductiveTubeBlock extends TubePillarBlock implements HeatConductingBlock
    // {

    public SimpleConductiveTubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                stateDefinition
                        .any()
                        .setValue(HEAT_LEVEL, HeatLevel.UNHEATED)
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X));

        /*
        // Replace the original default state registration when inheriting TubePillarBlock.
        registerDefaultState(defaultBlockState()
                .setValue(HEAT_LEVEL, HeatLevel.UNHEATED));
        */
    }

    // Remove this override when inheriting TubePillarBlock.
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
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HEAT_LEVEL);
    }

    @Override
    public boolean faceConductive(
            BlockState state,
            Direction direction
    ) {
        return state.getValue(AXIS).test(direction);
    }
}
