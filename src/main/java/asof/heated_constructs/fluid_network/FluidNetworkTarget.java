package asof.heated_constructs.fluid_network;

import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

public interface FluidNetworkTarget {
    public PipeNodeEndpoint getNode(Direction face, BlockPos pos, LevelAccessor level);
}
