package asof.heated_constructs.recipes.mixing_recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

public class DampRecipeInput implements RecipeInput {

    public NonNullList<ItemStack> items;
    // can be empty
    public Fluid inputFluid;

    public DampRecipeInput(NonNullList<ItemStack> items, Fluid inputFluid) {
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
