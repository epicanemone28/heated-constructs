package asof.heated_constructs.fluid_network.graph;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class PipeNodeDeadEnd extends PipeNodeEndpoint {
    public PipeNodeDeadEnd(BlockPos actorPosition, Level level) {
        super(actorPosition, level);
    }
}
