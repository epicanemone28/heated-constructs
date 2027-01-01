package asof.heated_constructs.network.fluid.connection;

// probably a bad way to implement this but anything with this interface will be clumped together as
// one
// "blob" node in the fluid graph, with every exposed face of the blob potentially connecting to
// pipes.
public interface FluidNetworkBlob {}
