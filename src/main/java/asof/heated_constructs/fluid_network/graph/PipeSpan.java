package asof.heated_constructs.fluid_network.graph;

import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;

/*

pipe spans can be 0 blocks long in some cases.

 */

public class PipeSpan {

    // always at the - of the two ends for consistency.
    public BlockPos start;

    public Axis direction;
    public int pipeCount;

    public boolean flowDir;

    // correspond to the -X/Y/Z and +X/Y/Z element. as there's no strictly defined order in the network,
    // it's better to store them in a fully consistent way, i think.
    public PipeNode negative;
    public PipeNode positive;

    public PipeSpan(BlockPos start, int pipeCount, Axis direction) {
        this.start = start;
        this.pipeCount = pipeCount;
        this.direction = direction;
    }

    public PipeNode getOther(PipeNode node){
        if(node == positive) return negative;
        if(node == negative) return positive;
        throw new RuntimeException("tried to get the opposite node of a node not connected to this span!");
    }
}
