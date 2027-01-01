package asof.heated_constructs.recipe.forging;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import org.jetbrains.annotations.NotNull;

import java.util.*;

public class RatioedRecipeInput implements RecipeInput {

    List<ItemStack> slots = new ArrayList<>();
    LinkedHashMap<ItemStack, Integer> items = new LinkedHashMap<>();

    public RatioedRecipeInput(NonNullList<ItemStack> inputItems) {
        for (ItemStack item : inputItems) {
            slots.add(item);
            if (item.isEmpty()) {
                continue;
            }
            items.put(item, items.getOrDefault(item, 0) + item.getCount());
        }
    }

    @Override
    public @NotNull ItemStack getItem(int index) {
        ItemStack[] stacks = items.sequencedKeySet().toArray(ItemStack[]::new);
        return stacks[index].copyWithCount(items.get(stacks[index]));
    }

    @Override
    public int size() {
        return items.size();
    }

    public HashSet<Integer> getUnusedSlotMap() {
        HashSet<Integer> slots = new HashSet<>();
        for (int i = 0; i < this.slots.size(); i++) {
            slots.add(i);
        }
        return slots;
    }

    public int getSlotMatchCount(WeightedIngredient ing) {
        int slots = 0;
        for (ItemStack item : this.slots) {
            if (ing.ingredient.test(item)) {
                slots++;
            }
        }

        return slots;
    }

    public boolean canUseSlots(
            List<WeightedIngredient> ingredients,
            HashSet<Integer> unusedSlots
    ) {
        HashSet<Integer> slots = new HashSet<>(unusedSlots);
        for (WeightedIngredient ing : ingredients) {
            if (this.getUsedSlots(ing, slots).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public List<Integer> getUsedSlots(
            WeightedIngredient ing,
            HashSet<Integer> unusedSlots
    ) {
        List<Integer> slots = new ArrayList<>();
        Iterator<Integer> iterator = unusedSlots.iterator();
        while (iterator.hasNext()) {
            int slot = iterator.next();

            if (ing.ingredient.test(this.slots.get(slot))) {
                slots.add(slot);
                iterator.remove();
            }
        }

        return slots;
    }
}
