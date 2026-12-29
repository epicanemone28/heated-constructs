package asof.heated_constructs.fluid_network;

import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import asof.heated_constructs.helpers.LevelBlockFace;

public interface FluidNetworkTarget {
    PipeNodeEndpoint getNode(LevelBlockFace face);
}
