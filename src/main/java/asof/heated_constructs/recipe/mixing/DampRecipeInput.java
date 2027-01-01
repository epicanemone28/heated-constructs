package asof.heated_constructs.recipe.mixing;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.material.Fluid;

@MethodsReturnNonnullByDefault
public class DampRecipeInput implements RecipeInput {

    public NonNullList<ItemStack> items;
    // can be empty
    public Fluid inputFluid;

    public DampRecipeInput(
            NonNullList<ItemStack> items,
            Fluid inputFluid
    ) {
        this.items = items;
        this.inputFluid = inputFluid;
    }

    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }
}
