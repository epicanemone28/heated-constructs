package asof.heated_constructs.blocks;

import asof.heated_constructs.blocks.entities.HeatNetworkReferenceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@ParametersAreNonnullByDefault
public class SimpleConductiveBlock extends Block implements HeatConductingBlock, EntityBlock {


    public SimpleConductiveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(heatLevelProperty);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new HeatNetworkReferenceBlockEntity(blockPos,blockState);
    }
}
