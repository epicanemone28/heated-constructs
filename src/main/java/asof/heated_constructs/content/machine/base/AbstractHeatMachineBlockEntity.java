package asof.heated_constructs.content.machine.base;

import asof.heated_constructs.network.heat.HeatNetwork;
import asof.heated_constructs.network.heat.connection.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractHeatMachineBlockEntity extends RandomizableContainerBlockEntity implements HeatNetworkMember, IItemHandlerModifiable {
    public HeatNetwork network;
    public NonNullList<ItemStack> items;

    public AbstractHeatMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
        this.items = NonNullList.create();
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
        if(level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void networkCircumstancesChanged(){
        if(level.isClientSide()) {
            return;
        }

        if(this.network != null) {
            this.network.notifyChange(level);
        }
        this.setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return null;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public int getSlots() {
        return this.items.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        ItemStack fromSlot = this.items.get(slot);
        if(isItemValid(slot,stack)){
            int toMove = Math.min(stack.getMaxStackSize()-fromSlot.getCount(),stack.getCount());
            if(!simulate){
                this.items.set(slot,stack.copyWithCount(fromSlot.getCount()+toMove));
            }
            ItemStack result = stack.copy();
            result.shrink(toMove);
            return result;
        }
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack fromSlot = this.items.get(slot);
        int toMove = Math.min(fromSlot.getCount(),amount);
        ItemStack result = fromSlot.copyWithCount(toMove);
        if(!simulate) {
            fromSlot.shrink(toMove);
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        ItemStack toStack = this.items.get(slot);
        return toStack.isEmpty() || ItemStack.isSameItemSameComponents(toStack,stack);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        this.items.set(slot,stack);
    }
}
