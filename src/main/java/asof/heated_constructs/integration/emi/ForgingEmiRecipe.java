package asof.heated_constructs.integration.emi;

import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.forging.WeightedIngredient;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ForgingEmiRecipe implements EmiRecipe {
    List<EmiIngredient> expectedInputs = new ArrayList<>();
    List<EmiStack> outputs = new ArrayList<>();
    ForgingRecipe recipe;

    ResourceLocation id;

    public ForgingEmiRecipe(
            ForgingRecipe recipe,
            ResourceLocation id
    ) {
        this.recipe = recipe;
        this.id = id;

        List<ItemStack> computedInputStacks = new ArrayList<>();

        List<WeightedIngredient> ingredients = recipe.getIngredientsAsList();

        double freePortion = 1;
        for (WeightedIngredient ingredient : ingredients) {
            freePortion -= ingredient.minFraction;
        }
        double addedFraction = freePortion / ingredients.size();

        double minFrac = 1;
        for (WeightedIngredient ingredient : ingredients) {
            minFrac = Math.min(minFrac, ingredient.minFraction + addedFraction);
        }

        double baseMultiplier = 4 / minFrac / recipe.getOutputMult();

        for (WeightedIngredient ingredient : recipe.getIngredientsAsList()) {
            int count = (int) (baseMultiplier * (ingredient.minFraction + addedFraction));

            expectedInputs.add(EmiIngredient.of(ingredient.getIngredient()).setAmount(count));
            computedInputStacks.add(ingredient.getIngredient().getItems()[0].copyWithCount(count));
        }

        outputs.addAll(recipe.process(computedInputStacks).stream().map(EmiStack::of).toList());
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return HeatedConstructsEmiPlugin.FORGING_CATEGORY;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return this.id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return this.expectedInputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return this.outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 54 + 6 + 54;
    }

    @Override
    public int getDisplayHeight() {
        return 54;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < 9; i++) {
            int x = i % 3 * 18;
            int y = i / 3 * 18;
            EmiIngredient stack =
                    i >= expectedInputs.size()
                            ? EmiIngredient.of(Ingredient.EMPTY)
                            : expectedInputs.get(i);

            SlotWidget slot = widgets.addSlot(stack, x, y);
            if (i < expectedInputs.size()) {
                WeightedIngredient ing = this.recipe.getIngredientsAsList().get(i);
                boolean minBoundExists = ing.minFraction > 0;
                boolean maxBoundExists = ing.maxFraction < 1;

                if (minBoundExists && maxBoundExists) {
                    slot.appendTooltip(
                            Component.translatable(
                                    "heated_constructs.tooltip.recipe_range_fraction",
                                    ing.minFraction * 100,
                                    ing.maxFraction * 100));
                } else if (minBoundExists) {
                    slot.appendTooltip(
                            Component.translatable(
                                    "heated_constructs.tooltip.recipe_min_fraction",
                                    ing.minFraction * 100));
                } else if (maxBoundExists) {
                    slot.appendTooltip(
                            Component.translatable(
                                    "heated_constructs.tooltip.recipe_max_fraction",
                                    ing.maxFraction * 100));
                }
            }

            EmiStack output = i >= outputs.size() ? EmiStack.EMPTY : outputs.get(i);
            widgets.addSlot(output, x + 60, y).recipeContext(this);
        }
    }
}
