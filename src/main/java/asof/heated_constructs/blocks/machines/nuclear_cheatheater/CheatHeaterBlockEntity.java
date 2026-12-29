package asof.heated_constructs.blocks.machines.nuclear_cheatheater;

import asof.heated_constructs.blocks.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterBlockEntities.CHEAT_HEATER_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class CheatHeaterBlockEntity extends AbstractHeatMachineBlockEntity {

    public CheatHeaterBlockEntity(BlockPos pos, BlockState blockState) {
        super(CHEAT_HEATER_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(0,ItemStack.EMPTY);
    }

    @Override
    public int getProduction() {
        return 24;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ServerHeatNetwork.readNetworkData(this,level,worldPosition, tag);

    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ServerHeatNetwork.writeNetworkData(this, tag);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
