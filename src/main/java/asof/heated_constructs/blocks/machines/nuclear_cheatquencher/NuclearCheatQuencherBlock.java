package asof.heated_constructs.blocks.machines.nuclear_cheatquencher;

import asof.heated_constructs.fluid_network.FluidNetworkTarget;
import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import asof.heated_constructs.fluid_network.graph.PipeNodeInput;
import asof.heated_constructs.helpers.LevelBlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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