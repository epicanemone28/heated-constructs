package asof.heated_constructs.content.block;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlockEntity;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ConveyorBeltBlockEntity extends BlockEntity {
    static final int TRAVEL_TICKS = 12;
    long started;
    Direction incoming;

    public final ItemStackHandler inventory =
            new ItemStackHandler(1) {
                @Override
                public boolean isItemValid(
                        int slot,
                        ItemStack stack
                ) {
                    return stack().isEmpty();
                }

                @Override
                protected void onContentsChanged(int slot) {
                    if (stack().isEmpty()) {
                        incoming = null;
                    }
                    setChanged();
                    if (level != null && !level.isClientSide) {
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                    }
                }

                @Override
                public ItemStack insertItem(
                        int slot,
                        ItemStack stack,
                        boolean simulate
                ) {
                    if (!simulate && stack().isEmpty()) {
                        start(facing());
                    }
                    return super.insertItem(slot, stack, simulate);
                }
            };

    public ConveyorBeltBlockEntity(
            BlockPos blockPosition,
            BlockState state
    ) {
        super(ModBlockEntities.BELT.get(), blockPosition, state);
    }

    public ItemStack stack() {
        return inventory.getStackInSlot(0);
    }

    Direction facing() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    private void start(Direction direction) {
        incoming = direction;
        started = level.getGameTime();
    }

    void accept(
            ItemStack stack,
            Direction direction
    ) {
        start(direction);
        inventory.setStackInSlot(0, stack);
    }

    // An input belt pointing into the machine must never take its own output.
    public boolean acceptsFrom(Direction travelDirection) {
        return facing() != travelDirection.getOpposite();
    }

    public boolean offerOutput(
            ItemStack output,
            Direction travelDirection
    ) {
        if (level.isClientSide
                || !acceptsFrom(travelDirection)
                || !stack().isEmpty()
                || output.isEmpty()) {
            return false;
        }
        accept(output.copy(), travelDirection);
        return true;
    }

    void tick() {
        if (stack().isEmpty() || level.getGameTime() - started < TRAVEL_TICKS) {
            return;
        }
        Direction direction = facing();
        BlockPos destinationPosition = worldPosition.relative(direction);
        if (!level.isLoaded(destinationPosition)) {
            return;
        }
        if (level.getBlockEntity(destinationPosition) instanceof ConveyorBeltBlockEntity belt) {
            if (belt.offerOutput(stack(), direction)) {
                inventory.setStackInSlot(0, ItemStack.EMPTY);
            }
            return;
        }
        ItemStack left = insert(level, destinationPosition, direction.getOpposite(), stack());
        if (left.getCount() != stack().getCount()) {
            inventory.setStackInSlot(0, left);
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putLong("Started", started);
        if (incoming != null) {
            tag.putString("Incoming", incoming.getName());
        }
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        started = tag.getLong("Started");
        incoming = Direction.byName(tag.getString("Incoming"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private static ItemStack insert(
            Level level,
            BlockPos blockPosition,
            Direction side,
            ItemStack stack
    ) {
        if (level.getBlockEntity(blockPosition) instanceof AbstractHeatMachineBlockEntity machine) {
            ItemStack left;
            if (machine instanceof ScarmetalSawBlockEntity) {
                left = machine.insertItem(ScarmetalSawBlockEntity.inputSlot, stack, false);
            } else if (machine instanceof ShuntDepotBlockEntity) {
                left = ItemHandlerHelper.insertItemStacked(machine, stack, false);
            } else {
                return stack;
            }
            if (left.getCount() != stack.getCount()) {
                machine.networkCircumstancesChanged();
                machine.updateStuff();
            }
            return left;
        }
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, blockPosition, side);
        return handler == null ? stack : ItemHandlerHelper.insertItemStacked(handler, stack, false);
    }
}
