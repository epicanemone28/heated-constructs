package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import static asof.heated_constructs.RegisterMisc.SCARMETAL_SAW_BLOCK_ENTITY;

public class ScarmetalSawBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;
    NonNullList<ItemStack> items = NonNullList.withSize(4,ItemStack.EMPTY);

    int inputSlot = 0;
    int[] outputSlots = new int[]{1,2,3};


    public ScarmetalSawBlockEntity(BlockPos pos, BlockState blockState) {
        super(SCARMETAL_SAW_BLOCK_ENTITY.get(), pos, blockState);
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
        return this.items.get(inputSlot).getCount() > 0 ? 4 : 1;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    public ItemInteractionResult click(Level level, BlockPos pos, ItemStack item, Player player, Direction face){

        ItemStack itemStack = this.items.get(inputSlot);
        if(!itemStack.isEmpty()){
            ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,itemStack);
            level.addFreshEntity(itemEntity);
        }

        this.items.set(inputSlot,item.copyWithCount(1));

        item.shrink(1);
        level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        if(this.network != null) network.notifyChange(level);
        return ItemInteractionResult.CONSUME;
    }

    public void tick(){

    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, ScarmetalSawBlockEntity be) {
        be.tick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        HeatNetwork.readNetworkData(this,tag,registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        HeatNetwork.writeNetworkData(this,tag,registries);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    // Return our packet here. This method returning a non-null result tells the game to use this packet for syncing.
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        // The packet uses the CompoundTag returned by #getUpdateTag. An alternative overload of #create exists
        // that allows you to specify a custom update tag, including the ability to omit data the client might not need.
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // Optionally: Run some custom logic when the packet is received.
    // The super/default implementation forwards to #loadAdditional.
    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(connection, packet, registries);
        // Do whatever you need to do here.
    }
}
