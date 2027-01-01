package asof.heated_constructs.content.machine.base;

import asof.heated_constructs.content.block.ConveyorBeltBlockEntity;
import asof.heated_constructs.network.heat.HeatNetwork;
import asof.heated_constructs.network.heat.connection.HeatNetworkMember;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

public abstract class AbstractHeatMachineBlockEntity extends RandomizableContainerBlockEntity
        implements HeatNetworkMember, IItemHandlerModifiable {
    public HeatNetwork network;
    public NonNullList<ItemStack> items;

    public AbstractHeatMachineBlockEntity(
            BlockEntityType<?> type,
            BlockPos blockPosition,
            BlockState blockState
    ) {
        super(type, blockPosition, blockState);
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
    public void onNetworkChanged() {}

    @Override
    public int getDrain() {
        return 0;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    private final Deque<ItemStack> waiting = new ArrayDeque<>();

    // Prefer the front, then either side, then the back. Only finished products enter this queue.
    private Direction outputSide() {
        Direction front =
                getBlockState()
                        .getOptionalValue(BlockStateProperties.HORIZONTAL_FACING)
                        .orElse(Direction.NORTH);
        Direction busy = null;
        for (Direction side :
                new Direction[] {
                    front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()
                }) {
            BlockPos target = worldPosition.relative(side);
            if (level.isLoaded(target)
                    && level.getBlockEntity(target) instanceof ConveyorBeltBlockEntity belt
                    && belt.acceptsFrom(side)) {
                if (belt.stack().isEmpty()) {
                    return side;
                }
                busy = side;
            }
        }
        return busy;
    }

    protected boolean routeOutput(ItemStack result) {
        if (level.isClientSide || result.isEmpty()) {
            return true;
        }
        Direction side = outputSide();
        if (side == null) {
            return false;
        }
        if (!waiting.isEmpty() || !sendToBelt(side, result)) {
            waiting.addLast(result.copy());
            updateStuff();
        }
        return true;
    }

    // Depot stacks already have a visible slot, so leave them there while the line is full.
    protected boolean transferStoredStack(ItemStack stack) {
        Direction side = outputSide();
        return side != null && sendToBelt(side, stack);
    }

    private boolean sendToBelt(
            Direction side,
            ItemStack result
    ) {
        return level.getBlockEntity(worldPosition.relative(side))
                        instanceof ConveyorBeltBlockEntity belt
                && belt.offerOutput(result, side);
    }

    protected boolean outputBlocked() {
        if (!level.isClientSide && !waiting.isEmpty()) {
            Direction side = outputSide();
            if (side == null || sendToBelt(side, waiting.getFirst())) {
                ItemStack result = waiting.removeFirst();
                if (side == null) {
                    Block.popResourceFromFace(level, worldPosition, Direction.UP, result);
                }
                updateStuff();
            }
        }
        return !waiting.isEmpty();
    }

    public Iterable<ItemStack> waitingOutputs() {
        return waiting;
    }

    public static void dropMachineContents(
            BlockState state,
            BlockState newState,
            Level level,
            BlockPos blockPosition
    ) {
        if (level.isClientSide || state.is(newState.getBlock())) {
            return;
        }
        if (level.getBlockEntity(blockPosition) instanceof AbstractHeatMachineBlockEntity machine) {
            machine.dropWaitingOutputs();
        }
        Containers.dropContentsOnDestroy(state, newState, level, blockPosition);
    }

    private void dropWaitingOutputs() {
        while (!waiting.isEmpty()) {
            Block.popResource(level, worldPosition, waiting.removeFirst());
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(tag, registries);
        ListTag results = new ListTag();
        for (ItemStack stack : waiting) {
            results.add(stack.save(registries));
        }
        tag.put("BeltOutputs", results);
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(tag, registries);
        waiting.clear();
        for (Tag result : tag.getList("BeltOutputs", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, result).ifPresent(waiting::addLast);
        }
    }

    public void updateStuff() {
        this.setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void networkCircumstancesChanged() {
        if (level.isClientSide()) {
            return;
        }

        if (this.network != null) {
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
    protected AbstractContainerMenu createMenu(
            int containerId,
            Inventory inventory
    ) {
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
    public ItemStack insertItem(
            int slot,
            ItemStack stack,
            boolean simulate
    ) {
        ItemStack fromSlot = this.items.get(slot);
        if (isItemValid(slot, stack)) {
            int toMove = Math.min(stack.getMaxStackSize() - fromSlot.getCount(), stack.getCount());
            if (!simulate) {
                this.items.set(slot, stack.copyWithCount(fromSlot.getCount() + toMove));
            }
            ItemStack result = stack.copy();
            result.shrink(toMove);
            return result;
        }
        return stack;
    }

    @Override
    public ItemStack extractItem(
            int slot,
            int amount,
            boolean simulate
    ) {
        ItemStack fromSlot = this.items.get(slot);
        int toMove = Math.min(fromSlot.getCount(), amount);
        ItemStack result = fromSlot.copyWithCount(toMove);
        if (!simulate) {
            fromSlot.shrink(toMove);
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(
            int slot,
            ItemStack stack
    ) {
        ItemStack toStack = this.items.get(slot);
        return toStack.isEmpty() || ItemStack.isSameItemSameComponents(toStack, stack);
    }

    @Override
    public void setStackInSlot(
            int slot,
            ItemStack stack
    ) {
        this.items.set(slot, stack);
    }
}
