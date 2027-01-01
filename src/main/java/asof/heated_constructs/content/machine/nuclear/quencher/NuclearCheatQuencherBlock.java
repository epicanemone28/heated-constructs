package asof.heated_constructs.content.machine.nuclear.quencher;

import asof.heated_constructs.network.fluid.connection.FluidNetworkTarget;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeEndpoint;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeInput;
import asof.heated_constructs.util.LevelBlockFace;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;

public class NuclearCheatQuencherBlock extends Block implements FluidNetworkTarget {
    public NuclearCheatQuencherBlock(Properties properties) {
        super(properties);
    }

    @Override
    public PipeNodeEndpoint getNode(LevelBlockFace face) {
        return new PipeNodeInput(face.getPos(), face.getLevel(), Fluids.WATER, 40);
    }
}
