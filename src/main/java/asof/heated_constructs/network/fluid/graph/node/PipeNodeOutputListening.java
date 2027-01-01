package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Consumer;

public class PipeNodeOutputListening extends PipeNodeOutput {

    Consumer<Fluid> fluidChangedListener;
    Consumer<Double> flowRateChangedListener;

    public PipeNodeOutputListening(
            BlockPos actorPosition,
            Level level,
            Consumer<Fluid> fluidChangedListener,
            Consumer<Double> flowRateChangedListener
    ) {
        super(actorPosition, level);
        this.fluidChangedListener = fluidChangedListener;
        this.flowRateChangedListener = flowRateChangedListener;
    }

    @Override
    public void fluidChanged(Fluid fluid) {
        this.fluidChangedListener.accept(fluid);
    }

    @Override
    public void flowRateChanged(double flowRate) {
        this.flowRateChangedListener.accept(flowRate);
    }
}
