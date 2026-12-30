package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

// inputs don't need to do much thankfully besides exist and be connected to a network

public class PipeNodeInput extends PipeNodeEndpoint {

    public double flowRate;
    public Fluid fluid;

    public PipeNodeInput(BlockPos actorPosition, Level level, Fluid fluid, double flowRate) {
        super(actorPosition, level);
        this.fluid = fluid;
        this.flowRate = flowRate;
    }

    @Override
    protected boolean isDisabled() {
        return false;
    }

    public void setFluidAndNotify(Fluid fluid, double flowRate){
        this.fluid = fluid;
        this.flowRate = flowRate;
        if(this.getNetwork() != null) {
            this.getNetwork().inputChanged(this);
        }

    }
}
