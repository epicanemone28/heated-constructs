package asof.heated_constructs.util;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public class ItemUtils {

    public static boolean TryInsertingItem(
            NonNullList<ItemStack> destinationInv,
            int toSlot,
            ItemStack from,
            int limit
    ) {
        return TryInsertingItem(destinationInv, toSlot, from, limit, Integer.MAX_VALUE, false);
    }

    public static boolean TryInsertingItem(
            NonNullList<ItemStack> destinationInv,
            int toSlot,
            ItemStack from,
            int limit,
            boolean simulate
    ) {
        return TryInsertingItem(destinationInv, toSlot, from, limit, Integer.MAX_VALUE, simulate);
    }

    public static boolean TryInsertingItem(
            NonNullList<ItemStack> destinationInv,
            int toSlot,
            ItemStack from,
            int limit,
            int transferLimit
    ) {
        return TryInsertingItem(destinationInv, toSlot, from, limit, transferLimit, false);
    }

    public static boolean TryInsertingItem(
            NonNullList<ItemStack> destinationInv,
            int toSlot,
            ItemStack from,
            int limit,
            int transferLimit,
            boolean simulate
    ) {
        limit = Math.min(limit, from.getMaxStackSize());
        ItemStack to = destinationInv.get(toSlot);

        if (to.isEmpty()) {
            int toMove = Math.min(from.getCount(), limit);
            toMove = Math.min(toMove, transferLimit);

            if (!simulate) {
                destinationInv.set(toSlot, from.copyWithCount(toMove));
                from.shrink(toMove);
            }

            return toMove > 0;
        }

        if (ItemStack.isSameItemSameComponents(to, from)) {
            int toMove = Math.min(to.getCount() + from.getCount(), limit) - to.getCount();
            toMove = Math.min(toMove, transferLimit);

            if (!simulate) {
                to.grow(toMove);
                from.shrink(toMove);
            }

            return toMove > 0;
        }

        return false;
    }
}
