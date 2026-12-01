package asof.heated_constructs.heat_network;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public interface HeatConductingBlock {
    default boolean faceConductive(BlockState state, Direction direction){
        return true;
    }
}
