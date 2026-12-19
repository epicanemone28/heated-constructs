package asof.heated_constructs.fluid_network.graph;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

// inputs don't need to do much thankfully besides exist and be connected to a network

public class PipeNodeInput extends PipeNodeEndpoint {

    public float flowRate;
    public Fluid fluid;

    public PipeNodeInput(BlockPos actorPosition, Level level, Fluid fluid, float flowRate) {
        super(actorPosition, level);
        this.fluid = fluid;
        this.flowRate = flowRate;
    }

    @Override
    boolean isDisabled() {
        return false;
    }

    @Override
    boolean isOutput() {
        return false;
    }
}
