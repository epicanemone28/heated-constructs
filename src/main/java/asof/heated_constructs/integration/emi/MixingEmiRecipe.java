package asof.heated_constructs.integration.emi;

import asof.heated_constructs.integration.RecipeGrid;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.recipe.rending.ChancedOutput;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MixingEmiRecipe implements EmiRecipe {
    List<EmiIngredient> inputs = new ArrayList<>();
    List<EmiStack> outputs = new ArrayList<>();

    ResourceLocation id;

    public MixingEmiRecipe(
            MixingRecipe recipe,
            ResourceLocation id
    ) {
        this.id = id;

        if (recipe.getInputFluid() != Fluids.EMPTY) {
            inputs.add(EmiStack.of(recipe.getInputFluid()));
        }
        if (recipe.getOutputFluid() != Fluids.EMPTY) {
            outputs.add(EmiStack.of(recipe.getOutputFluid()));
        }

        for (SizedIngredient ingredient : recipe.getSizedIngredients()) {
            inputs.add(EmiIngredient.of(ingredient.ingredient()).setAmount(ingredient.count()));
        }

        for (ChancedOutput output : recipe.getResults()) {
            outputs.add(
                    EmiStack.of(output.getStack())
                            .setAmount(output.getStack().getCount())
                            .setChance(output.getChance()));
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return HeatedConstructsEmiPlugin.MIXING_CATEGORY;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return this.id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return this.inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return this.outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 150;
    }

    @Override
    public int getDisplayHeight() {
        return 56;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(dev.emi.emi.api.render.EmiTexture.EMPTY_ARROW, 63, 20);
        for (int i = 0; i < inputs.size(); i++) {
            widgets.addSlot(inputs.get(i), RecipeGrid.x(28, i, inputs.size()), RecipeGrid.y(i, inputs.size()));
        }
        for (int i = 0; i < outputs.size(); i++) {
            widgets.addSlot(
                            outputs.get(i),
                            RecipeGrid.x(122, i, outputs.size()),
                            RecipeGrid.y(i, outputs.size()))
                    .recipeContext(this);
        }
    }
}
