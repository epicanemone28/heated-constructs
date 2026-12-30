package asof.heated_constructs.network.fluid.connection;

import asof.heated_constructs.network.fluid.graph.node.PipeNodeEndpoint;
import asof.heated_constructs.util.LevelBlockFace;

public interface FluidNetworkTarget {
    PipeNodeEndpoint getNode(LevelBlockFace face);
}
