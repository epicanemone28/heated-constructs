package asof.heated_constructs.network.fluid.graph;

import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlockEntity;
import asof.heated_constructs.network.fluid.FlowDirection;
import asof.heated_constructs.network.fluid.FluidNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;

/**
 * Axis-aligned connection ordered from the negative end to the positive end.
 * A machine directly against a junction creates a span with no tube blocks.
 */
public class PipeSpan {

    public FluidNetwork network;

    // always at the negative of the two ends for consistency.
    public BlockPos start;
    public Level level;
    public Axis axis;
    public FlowDirection flowDir = FlowDirection.STANDSTILL;

    /** Supply in b/h along the positive axis. Negative values reverse flow, NaN means unresolved. */
    public double signedSupply;

    public int pipeCount;
    public PipeNode negative;
    public PipeNode positive;

    public PipeSpan(
            BlockPos start,
            Level level,
            int pipeCount,
            Axis direction
    ) {
        this.level = level;
        this.start = start;
        this.pipeCount = pipeCount;
        this.axis = direction;
    }

    public Direction getDirection() {
        return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
    }

    // returns the other pipe node when given the source node. direction-agnostic for relatively
    // nicely written code
    public PipeNode getOther(PipeNode node) {
        if (node == positive) {
            return negative;
        }
        if (node == negative) {
            return positive;
        }
        throw new RuntimeException("tried to get the opposite node of a node not connected to this span!");
    }

    public void syncFluidData() {

        for (int i = 0; i < pipeCount; i++) {
            if (level.getBlockEntity(start.relative(getDirection(), i))
                    instanceof VisibleFluidTubeBlockEntity be) {
                be.setFluidData(this.network.currentFluid, this.flowDir);
            }
        }
    }
}
