package asof.heated_constructs.blocks;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.heat_network.HeatConductingBlock;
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

import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;

@ParametersAreNonnullByDefault
public class SimpleConductivePillarBlock extends RotatedPillarBlock implements HeatConductingBlock {
    public SimpleConductivePillarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(heatLevelProperty, HeatLevel.UNHEATED).setValue(BlockStateProperties.AXIS, Direction.Axis.X));
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch(state.getValue(AXIS)){
            case X -> Block.box(0,4,4,16,12,12);
            case Y -> Block.box(4,0,4,12,16,12);
            case Z -> Block.box(4,4,0,12,12,16);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(heatLevelProperty);
    }

    @Override
    public boolean faceConductive(BlockState state, Direction direction) {
        return state.getValue(AXIS).test(direction);
    }
}
