package asof.heated_constructs.recipes.emi;

import asof.heated_constructs.recipes.mixing_recipe.MixingRecipe;
import asof.heated_constructs.recipes.rending.ChancedOutput;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static asof.heated_constructs.HeatedConstructs.MODID;


public class MixingEmiRecipe implements EmiRecipe {
    static ResourceLocation OPEN_TANK = ResourceLocation.fromNamespaceAndPath(MODID,"textures/gui/sprites/widget/open_tank.png");
    static ResourceLocation CURVED_ARROW = ResourceLocation.fromNamespaceAndPath(MODID,"textures/gui/sprites/widget/curved_arrow.png");

    Fluid inputFluid;
    Fluid outputFluid;
    List<EmiIngredient> inputs = new ArrayList<>();
    List<EmiStack> outputs = new ArrayList<>();

    MixingRecipe recipe;

    ResourceLocation id;

    public MixingEmiRecipe(MixingRecipe recipe, ResourceLocation id) {
        this.recipe = recipe;
        this.id = id;

        this.inputFluid = recipe.getInputFluid();
        this.outputFluid = recipe.getOutputFluid();

        for (SizedIngredient ingredient : recipe.getSizedIngredients()) {
            inputs.add(EmiIngredient.of(ingredient.ingredient()).setAmount(ingredient.count()));
        }
        inputs.add(EmiStack.of(inputFluid));

        for (ChancedOutput output : recipe.getResults()) {
            outputs.add(EmiStack.of(output.getStack()).setAmount(output.getStack().getCount()).setChance(output.getChance()));
        }
        outputs.add(EmiStack.of(outputFluid));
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
        return 96;
    }

    @Override
    public int getDisplayHeight() {
        return 48;
    }

    public void drawOpenTank(WidgetHolder widgets, int x, int y, int w){
        widgets.addTexture(OPEN_TANK,x,y,1,21,0,0,1,21,150,21);
        widgets.addTexture(OPEN_TANK,x+1,y,w-2,21,1,0,w-2,21,150,21);
        widgets.addTexture(OPEN_TANK,x+w-1,y,1,21,149,0,1,21,150,21);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        drawOpenTank(widgets,0,2,64);
        for (int l = 0; l < inputs.size()-1; l++) {
            widgets.addSlot(inputs.get(l),32+l*18-inputs.size()*9+9,0).drawBack(false);
        }
        if(inputFluid != Fluids.EMPTY){
            widgets.addTank(EmiStack.of(inputFluid).setAmount(1000),0,7,64,16,1000).drawBack(false);
        }

        widgets.addTexture(CURVED_ARROW,66,8,24,11,0,0,24,11,24,11);

        int offset = 25;

        drawOpenTank(widgets,0,2+offset,96);
        for (int l = 0; l < outputs.size()-1; l++) {
            widgets.addSlot(outputs.get(l),90-(outputs.size()-l-1)*18,offset).drawBack(false).recipeContext(this);
        }
        if(outputFluid != Fluids.EMPTY){
            widgets.addTank(EmiStack.of(outputFluid).setAmount(1000),0,7+offset,96,16,1000).drawBack(false).recipeContext(this);
        }
    }
}
