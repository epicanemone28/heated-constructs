package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** Producer port whose rate describes offered supply in b/h. */
public class PipeNodeInput extends PipeNodeEndpoint {

    public double flowRate;
    public Fluid fluid;

    public PipeNodeInput(
            BlockPos actorPosition,
            Level level,
            Fluid fluid,
            double flowRate
    ) {
        super(actorPosition, level);
        this.fluid = fluid;
        this.flowRate = flowRate;
    }

    @Override
    protected boolean isDisabled() {
        return super.isDisabled();
    }

    /** Updates the attached graph only when the fluid or offered rate changes. */
    public void setFluidAndNotify(
            Fluid fluid,
            double flowRate
    ) {
        if (this.fluid == fluid && this.flowRate == flowRate) {
            return;
        }
        this.fluid = fluid;
        this.flowRate = flowRate;
        if (this.getNetwork() != null) {
            this.getNetwork().inputChanged(this);
        }
    }
}
