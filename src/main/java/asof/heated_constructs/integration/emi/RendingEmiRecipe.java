package asof.heated_constructs.integration.emi;

import asof.heated_constructs.recipe.rending.ChancedOutput;
import asof.heated_constructs.recipe.rending.RendingRecipe;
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

import static asof.heated_constructs.HeatedConstructs.MOD_ID;


public class RendingEmiRecipe implements EmiRecipe {
    static ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(MOD_ID,"textures/gui/sprites/widget/rending_output_bg.png");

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
        return 88;
    }

    @Override
    public int getDisplayHeight() {
        return 36;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(texture,32,0,54,36,0,0,54,36,54,36);

        widgets.addSlot(this.input,2,5).large(true);

        int outputEntries = this.outputs.size();

        int i = 0;
        int width = Math.max((int) Math.ceil((double) outputEntries/2),3);
        for (EmiStack output : this.outputs) {
            int row = i/width;
            int x = 32 + i%width * 18 + row * 9;
            int y = row * 18;

            widgets.addSlot(output,x,y).recipeContext(this);

            i++;
        }
    }
}
