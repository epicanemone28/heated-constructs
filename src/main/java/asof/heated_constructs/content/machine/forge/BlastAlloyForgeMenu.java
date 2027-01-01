package asof.heated_constructs.content.machine.forge;

import static asof.heated_constructs.registry.ModBlocks.BLAST_ALLOY_FORGE;
import static asof.heated_constructs.registry.ModMenus.BLAST_ALLOY_FORGE_MENU;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.List;

public class BlastAlloyForgeMenu extends AbstractContainerMenu {

    public SlotItemHandler[] forgeSlots = new SlotItemHandler[9];
    public List<Integer> invSlotIndexes = new ArrayList<>();
    public List<Integer> forgeSlotIndexes = new ArrayList<>();
    ContainerLevelAccess access;

    public BlastAlloyForgeMenu(
            int containerId,
            Inventory playerInventory,
            FriendlyByteBuf extraData
    ) {
        this(containerId, playerInventory, new ItemStackHandler(9), ContainerLevelAccess.NULL);
    }

    public BlastAlloyForgeMenu(
            int containerId,
            Inventory playerInventory,
            IItemHandler dataInventory,
            ContainerLevelAccess access
    ) {
        super(BLAST_ALLOY_FORGE_MENU.get(), containerId);

        for (int slotIndex = 0; slotIndex < 9; slotIndex++) {
            int x = (slotIndex % 3) * 18 + 8;
            int y = slotIndex / 3 * 18 + 17;
            forgeSlots[slotIndex] = new SlotItemHandler(dataInventory, slotIndex, x, y);
            forgeSlotIndexes.add(this.slots.size());
            this.addSlot(forgeSlots[slotIndex]);
        }

        for (int col = 0; col < 9; col++) {
            invSlotIndexes.add(this.slots.size());
            this.addSlot(new Slot(playerInventory, col, col * 18 + 8, 84 + 3 * 18 + 4));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                invSlotIndexes.add(this.slots.size());
                this.addSlot(new Slot(playerInventory, 9 + row * 9 + col, col * 18 + 8, 84 + row * 18));
            }
        }

        this.access = access;
    }

    @Override
    public ItemStack quickMoveStack(
            Player player,
            int slotIndex
    ) {
        ItemStack item = this.slots.get(slotIndex).getItem();
        if (forgeSlotIndexes.contains(slotIndex)) {
            if (!moveItemStackTo(
                    item, invSlotIndexes.getFirst(), invSlotIndexes.getLast() + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (invSlotIndexes.contains(slotIndex)) {
            if (!moveItemStackTo(
                    item, forgeSlotIndexes.getFirst(), forgeSlotIndexes.getLast() + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        return item;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute(
                (level, blockPosition) -> {
                    if (level.getBlockEntity(blockPosition)
                            instanceof BlastAlloyForgeBlockEntity forge) {
                        forge.updateStuff();
                    }
                });
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, BLAST_ALLOY_FORGE.get());
    }
}
