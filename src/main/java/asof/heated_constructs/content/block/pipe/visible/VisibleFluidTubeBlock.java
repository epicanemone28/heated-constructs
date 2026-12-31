package asof.heated_constructs.content.block.pipe.visible;

import asof.heated_constructs.content.block.conductive.TubePillarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class VisibleFluidTubeBlock extends TubePillarBlock implements EntityBlock {
    public VisibleFluidTubeBlock(Properties properties) {
        super(properties);
    }

    public static boolean isAligned(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof VisibleFluidTubeBlock && state.getValue(AXIS) == axis;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new VisibleFluidTubeBlockEntity(blockPos,blockState);
    }
}
