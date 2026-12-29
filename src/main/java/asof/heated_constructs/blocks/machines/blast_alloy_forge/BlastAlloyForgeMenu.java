package asof.heated_constructs.blocks.machines.blast_alloy_forge;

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

import static asof.heated_constructs.RegisterIndustryBlocks.BLAST_ALLOY_FORGE;
import static asof.heated_constructs.RegisterMenus.BLAST_ALLOY_FORGE_MENU;

public class BlastAlloyForgeMenu extends AbstractContainerMenu {

    ContainerLevelAccess access;
    public SlotItemHandler[] forgeSlots = new SlotItemHandler[9];

    public BlastAlloyForgeMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, new ItemStackHandler(9),ContainerLevelAccess.NULL);
    }

    public List<Integer> invSlotIndexes = new ArrayList<>();
    public List<Integer> forgeSlotIndexes = new ArrayList<>();

    public BlastAlloyForgeMenu(int containerId, Inventory playerInventory, IItemHandler dataInventory, ContainerLevelAccess access) {
        super(BLAST_ALLOY_FORGE_MENU.get(), containerId);

        for (int i = 0; i < 9; i++) {
            int x = (i%3) * 18 + 8;
            int y = i/3 * 18 + 14;
            forgeSlots[i] = new SlotItemHandler(dataInventory,i,x,y);
            forgeSlotIndexes.add(this.slots.size());
            this.addSlot(forgeSlots[i]);
        }

        for(int col = 0; col < 9; col++) {
            invSlotIndexes.add(this.slots.size());
            this.addSlot(new Slot(playerInventory, col, col * 18 + 8, 104 + 3 * 18 + 4));
        }

        for(int row = 0; row<3; row++){
            for(int col = 0; col < 9; col++){
                invSlotIndexes.add(this.slots.size());
                this.addSlot(new Slot(playerInventory,9+row*9+col,col*18+8,104+row*18));
            }
        }

        this.access = access;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int i) {
        ItemStack item = this.slots.get(i).getItem();
        if(forgeSlotIndexes.contains(i)){
            if(!moveItemStackTo(item,invSlotIndexes.getFirst(),invSlotIndexes.getLast()+1,false)){
                return ItemStack.EMPTY;
            }
        } else if (invSlotIndexes.contains(i)) {
            if(!moveItemStackTo(item,forgeSlotIndexes.getFirst(),forgeSlotIndexes.getLast()+1,false)){
                return ItemStack.EMPTY;
            }
        }
        return item;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access,player,BLAST_ALLOY_FORGE.get());
    }

}
