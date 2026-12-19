package asof.heated_constructs.fluid_network.graph;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public abstract class PipeNodeOutput extends PipeNodeEndpoint {

    public PipeNodeOutput(BlockPos actorPosition, Level level) {
        super(actorPosition, level);
    }

    // called every tick
    abstract void recieveFluid(Fluid fluid, int fluidAmt);

    @Override
    boolean isDisabled() {
        return false;
    }

    boolean isOutput(){
        return true;
    }
}
