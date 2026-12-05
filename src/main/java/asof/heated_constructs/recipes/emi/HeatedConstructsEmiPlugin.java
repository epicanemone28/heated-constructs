package asof.heated_constructs.recipes.emi;

import asof.heated_constructs.recipes.RendingRecipe;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterIndustryBlocks.SCARMETAL_SAW;
import static asof.heated_constructs.recipes.RegisterRecipeStuff.RENDING_RECIPE_TYPE;

@EmiEntrypoint
public final class HeatedConstructsEmiPlugin implements EmiPlugin {

    private static final EmiStack SAW_WORKSTATION = EmiStack.of(SCARMETAL_SAW.get());
    public static EmiRecipeCategory RENDING_CATEGORY  = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(MODID,"rending"),
            SAW_WORKSTATION,
            SAW_WORKSTATION
    );

    @Override
    public void register(EmiRegistry registry) {

        registry.addCategory(RENDING_CATEGORY);
        registry.addWorkstation(RENDING_CATEGORY,SAW_WORKSTATION);

        List<RecipeHolder<RendingRecipe>> rendingRecipes = registry.getRecipeManager().getAllRecipesFor(RENDING_RECIPE_TYPE.get());
        for(RecipeHolder<RendingRecipe> recipe : rendingRecipes){
            registry.addRecipe(new RendingEmiRecipe(recipe.value(),recipe.id()));
        }
    }

    @Override
    public void initialize(EmiInitRegistry registry) {
        EmiPlugin.super.initialize(registry);
    }
}
