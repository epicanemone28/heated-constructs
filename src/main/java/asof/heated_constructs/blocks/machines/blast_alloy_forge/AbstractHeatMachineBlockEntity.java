package asof.heated_constructs.blocks.machines.blast_alloy_forge;

import asof.heated_constructs.heat_network.HeatNetwork;
import asof.heated_constructs.heat_network.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractHeatMachineBlockEntity extends BlockEntity implements HeatNetworkMember {
    public HeatNetwork network;

    public AbstractHeatMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public void leftNetwork(@Nullable HeatNetwork network) {
        this.network = null;
        setChanged();
    }

    @Override
    public void joinedNewNetwork(HeatNetwork network) {
        this.network = network;
        setChanged();
    }

    @Override
    public HeatNetwork getCurrentNetwork() {
        return this.network;
    }

    // called when anything changes on the network
    @Override
    public void onNetworkChanged() {

    }

    @Override
    public int getDrain() {
        return 0;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    public void updateStuff(){
        this.setChanged();
        if(level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public void networkCircumstancesChanged(){
        if(this.network != null) this.network.notifyChange(level);
        this.setChanged();
    }
}
