package asof.heated_constructs.recipes.emi;

import asof.heated_constructs.recipes.ChancedOutput;
import asof.heated_constructs.recipes.RendingRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


public class RendingEmiRecipe implements EmiRecipe {

    EmiIngredient input;
    List<EmiStack> outputs = new ArrayList<>();

    ResourceLocation id;

    public RendingEmiRecipe(RendingRecipe recipe, ResourceLocation id) {
        this.id = id;

        SizedIngredient ing = recipe.getIngredient();
        input = EmiIngredient.of(ing.ingredient()).setAmount(ing.count());

        for(ChancedOutput output : recipe.getOutputList()){
            outputs.add(EmiStack.of(output.getStack()).setChance(output.getChance()));
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return HeatedConstructsEmiPlugin.RENDING_CATEGORY;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return this.id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of(input);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return this.outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 100;
    }

    @Override
    public int getDisplayHeight() {
        return 36;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(this.input,0,0);

        int outputEntries = this.outputs.size();

        int i = 0;
        int width = Math.max((int) Math.ceil((double) outputEntries/2),3);
        for (EmiStack output : this.outputs) {
            int row = i/width;
            int x = 24 + i%width * 18 + row * 9;
            int y = row * 18;

            widgets.addSlot(output,x,y).recipeContext(this);

            i++;
        }
    }
}
