package asof.heated_constructs.integration.jei;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.recipe.rending.RendingRecipe;
import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.registry.ModRecipes;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

@JeiPlugin
public final class HeatedConstructsJeiPlugin implements IModPlugin {
    private static final RecipeType<RecipeHolder<ForgingRecipe>> FORGING =
            RecipeType.createRecipeHolderType(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "forging"));
    private static final RecipeType<RecipeHolder<MixingRecipe>> MIXING =
            RecipeType.createRecipeHolderType(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "mixing"));
    private static final RecipeType<RecipeHolder<RendingRecipe>> RENDING =
            RecipeType.createRecipeHolderType(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "rending"));

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new MachineCategory<>(FORGING, ModBlocks.BLAST_ALLOY_FORGE.get(), gui),
                new MachineCategory<>(MIXING, ModBlocks.MIXER.get(), gui),
                new MachineCategory<>(RENDING, ModBlocks.SCARMETAL_SAW.get(), gui));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(FORGING, ModBlocks.BLAST_ALLOY_FORGE.get());
        registration.addRecipeCatalysts(MIXING, ModBlocks.MIXER.get());
        registration.addRecipeCatalysts(RENDING, ModBlocks.SCARMETAL_SAW.get());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RecipeManager manager = level.getRecipeManager();
        registration.addRecipes(FORGING, manager.getAllRecipesFor(ModRecipes.FORGING_RECIPE_TYPE.get()));
        registration.addRecipes(MIXING, manager.getAllRecipesFor(ModRecipes.MIXING_RECIPE_TYPE.get()));
        registration.addRecipes(RENDING, manager.getAllRecipesFor(ModRecipes.RENDING_RECIPE_TYPE.get()));
    }
}
