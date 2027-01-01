package asof.heated_constructs.integration.emi;

import static asof.heated_constructs.registry.ModBlocks.*;
import static asof.heated_constructs.registry.ModRecipes.*;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.recipe.rending.RendingRecipe;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

@EmiEntrypoint
public final class HeatedConstructsEmiPlugin implements EmiPlugin {

    private static final EmiStack SAW_WORKSTATION = EmiStack.of(SCARMETAL_SAW.get());
    private static final EmiStack FORGE_WORKSTATION = EmiStack.of(BLAST_ALLOY_FORGE.get());
    private static final EmiStack MIXER_WORKSTATION = EmiStack.of(MIXER.get());
    public static EmiRecipeCategory RENDING_CATEGORY =
            new EmiRecipeCategory(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "rending"),
                    SAW_WORKSTATION,
                    SAW_WORKSTATION);
    public static EmiRecipeCategory FORGING_CATEGORY =
            new EmiRecipeCategory(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "forging"),
                    FORGE_WORKSTATION,
                    FORGE_WORKSTATION);
    public static EmiRecipeCategory MIXING_CATEGORY =
            new EmiRecipeCategory(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "mixing"),
                    MIXER_WORKSTATION,
                    MIXER_WORKSTATION);

    @Override
    public void register(EmiRegistry registry) {

        registry.addCategory(RENDING_CATEGORY);
        registry.addWorkstation(RENDING_CATEGORY, SAW_WORKSTATION);
        registry.addCategory(FORGING_CATEGORY);
        registry.addWorkstation(FORGING_CATEGORY, FORGE_WORKSTATION);
        registry.addCategory(MIXING_CATEGORY);
        registry.addWorkstation(MIXING_CATEGORY, MIXER_WORKSTATION);

        List<RecipeHolder<RendingRecipe>> rendingRecipes =
                registry.getRecipeManager().getAllRecipesFor(RENDING_RECIPE_TYPE.get());
        for (RecipeHolder<RendingRecipe> recipe : rendingRecipes) {
            registry.addRecipe(new RendingEmiRecipe(recipe.value(), recipe.id()));
        }

        List<RecipeHolder<ForgingRecipe>> forgingRecipes =
                registry.getRecipeManager().getAllRecipesFor(FORGING_RECIPE_TYPE.get());
        for (RecipeHolder<ForgingRecipe> recipe : forgingRecipes) {
            // An empty optional tag has no representative stack for the ratio preview.
            if (recipe.value().getIngredientsAsList().isEmpty()
                    || recipe.value().getIngredientsAsList().stream()
                            .anyMatch(i -> i.getIngredient().getItems().length == 0)) {
                continue;
            }
            registry.addRecipe(new ForgingEmiRecipe(recipe.value(), recipe.id()));
        }

        List<RecipeHolder<MixingRecipe>> mixingRecipes =
                registry.getRecipeManager().getAllRecipesFor(MIXING_RECIPE_TYPE.get());
        for (RecipeHolder<MixingRecipe> recipe : mixingRecipes) {
            registry.addRecipe(new MixingEmiRecipe(recipe.value(), recipe.id()));
        }
    }

    @Override
    public void initialize(EmiInitRegistry registry) {
        EmiPlugin.super.initialize(registry);
    }
}
