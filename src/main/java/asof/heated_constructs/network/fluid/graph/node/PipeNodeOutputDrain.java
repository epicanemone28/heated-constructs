package asof.heated_constructs.network.fluid.graph.node;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

// represents an open pipe facing an empty/fluidloggable space.

public class PipeNodeOutputDrain extends PipeNodeOutput {

    Fluid lastFluid = Fluids.EMPTY;
    int bufferedFluid = 0;

    public PipeNodeOutputDrain(
            BlockPos actorPosition,
            Level level
    ) {
        super(actorPosition, level);
    }

    @Override
    void recieveFluid(
            Fluid fluid,
            int fluidAmt
    ) {
        if (fluid != lastFluid) {
            bufferedFluid = 0;
            lastFluid = fluid;
        }

        bufferedFluid += fluidAmt;
        if (bufferedFluid >= 1000) {
            bufferedFluid -= 1000;
            level.setBlock(actorPosition, fluid.defaultFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void fluidChanged(Fluid fluid) {
        if (fluid != lastFluid) {
            bufferedFluid = 0;
        }
        lastFluid = fluid;
    }

    @Override
    public void flowRateChanged(double flowRate) {}

    @Override
    protected boolean isDisabled() {
        return !level.getBlockState(actorPosition).isAir();
    }
}
