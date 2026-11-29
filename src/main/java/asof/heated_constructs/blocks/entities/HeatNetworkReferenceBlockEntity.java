package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import static asof.heated_constructs.RegisterMisc.HEAT_NETWORK_REFERENCE;

public class HeatNetworkReferenceBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;

    public HeatNetworkReferenceBlockEntity(BlockPos pos, BlockState blockState) {
        super(HEAT_NETWORK_REFERENCE.get(), pos, blockState);
    }

    @Override
    public void leftNetwork(HeatNetwork network) {
        this.network = null;
    }

    @Override
    public void joinedNewNetwork(HeatNetwork network) {
        this.network = network;
    }

    @Override
    public HeatNetwork getCurrentNetwork() {
        return this.network;
    }

    @Override
    public void networkStatusChanged() {

    }

    @Override
    public int getDrain() {
        return 0;
    }

    @Override
    public int getProduction() {
        return 0;
    }
}
