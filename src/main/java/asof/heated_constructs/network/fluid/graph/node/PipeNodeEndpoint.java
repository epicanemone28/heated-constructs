package asof.heated_constructs.network.fluid.graph.node;

import asof.heated_constructs.network.fluid.FluidNetwork;
import asof.heated_constructs.network.fluid.graph.PipeNode;
import asof.heated_constructs.network.fluid.graph.PipeSpan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

public abstract class PipeNodeEndpoint extends PipeNode {

    public PipeSpan connection;
    public BlockPos actorPosition;
    public Level level;

    public PipeNodeEndpoint(
            BlockPos actorPosition,
            Level level
    ) {
        this.actorPosition = actorPosition;
        this.level = level;
    }

    public @Nullable FluidNetwork getNetwork() {
        if (this.connection == null) {
            return null;
        }
        return this.connection.network;
    }

    @Override
    protected boolean isDisabled() {
        return false;
    }

    @Override
    public void joinSpan(PipeSpan span) {
        this.connection = span;
    }

    @Override
    public void leaveSpan(PipeSpan span) {
        if (this.connection != span) {
            throw new RuntimeException("tried to leave a span this node wasn't even connected to");
        }
        this.connection = null;
    }
}
