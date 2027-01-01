package asof.heated_constructs.network.fluid.connection;

import asof.heated_constructs.network.fluid.graph.node.PipeNodeEndpoint;
import asof.heated_constructs.util.LevelBlockFace;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public interface FluidNetworkTarget {
    default boolean acceptsConnection(
            BlockState state,
            Direction face
    ) {
        return true;
    }

    PipeNodeEndpoint getNode(LevelBlockFace face);
}
