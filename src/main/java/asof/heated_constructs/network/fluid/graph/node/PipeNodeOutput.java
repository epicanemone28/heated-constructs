package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public abstract class PipeNodeOutput extends PipeNodeEndpoint {

    public PipeNodeOutput(
            BlockPos actorPosition,
            Level level
    ) {
        super(actorPosition, level);
    }

    // called every tick
    void recieveFluid(
            Fluid fluid,
            int fluidAmt
    ) {}
    ;

    // called whenever the attached network's current fluid changes
    public abstract void fluidChanged(Fluid fluid);

    // called whenever the attached network's fluid speed changes (e.g. fluid spread between more
    // outputs..)
    public abstract void flowRateChanged(double flowRate);

    @Override
    protected boolean isDisabled() {
        return false;
    }
}
