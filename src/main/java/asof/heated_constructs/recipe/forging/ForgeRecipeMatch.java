package asof.heated_constructs.recipe.forging;

import static asof.heated_constructs.registry.ModRecipes.FORGING_RECIPE_TYPE;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ForgeRecipeMatch {
    public List<Integer> slots;
    public ForgingRecipe recipe;
    public ResourceLocation id;

    private ForgeRecipeMatch(
            List<Integer> slots,
            RecipeHolder<ForgingRecipe> recipe
    ) {
        this.slots = slots;
        this.recipe = recipe.value();
        this.id = recipe.id();
    }

    public static List<ForgeRecipeMatch> getAllRecipes(
            RecipeManager manager,
            Level level,
            NonNullList<ItemStack> stacks
    ) {
        List<ForgeRecipeMatch> matches = new ArrayList<>();

        RatioedRecipeInput input = new RatioedRecipeInput(stacks);
        HashSet<Integer> unusedSlots = input.getUnusedSlotMap();
        List<RecipeHolder<ForgingRecipe>> recipes = manager.getRecipesFor(FORGING_RECIPE_TYPE.get(), input, level);

        for (RecipeHolder<ForgingRecipe> recipe : recipes) {
            if (!input.canUseSlots(recipe.value().getIngredientsAsList(), unusedSlots)) {
                continue;
            }

            List<Integer> slots = new ArrayList<>();
            for (WeightedIngredient ing : recipe.value().getIngredientsAsList()) {
                slots.addAll(input.getUsedSlots(ing, unusedSlots));
            }
            matches.add(new ForgeRecipeMatch(slots, recipe));
        }

        return matches;
    }
}
