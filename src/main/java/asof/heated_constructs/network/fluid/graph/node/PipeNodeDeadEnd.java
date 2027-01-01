package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class PipeNodeDeadEnd extends PipeNodeEndpoint {
    public PipeNodeDeadEnd(
            BlockPos actorPosition,
            Level level
    ) {
        super(actorPosition, level);
    }
}
