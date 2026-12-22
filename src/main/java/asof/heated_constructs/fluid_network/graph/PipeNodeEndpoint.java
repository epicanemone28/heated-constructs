package asof.heated_constructs.fluid_network.graph;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public abstract class PipeNodeEndpoint extends PipeNode {

    public PipeSpan connection;
    public BlockPos actorPosition;
    public Level level;

    public PipeNodeEndpoint(BlockPos actorPosition, Level level) {
        this.actorPosition = actorPosition;
        this.level = level;
    }

    public PipeNodeEndpoint setConnection(PipeSpan connection){
        this.connection = connection;
        return this;
    }

    @Override
    boolean isDisabled() {
        return false;
    }

    abstract boolean isOutput();

    @Override
    public void joinSpan(PipeSpan span) {
        this.connection = span;
    }
}
