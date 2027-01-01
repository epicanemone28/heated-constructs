package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.recipe.rending.RendingRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, HeatedConstructs.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, HeatedConstructs.MOD_ID);

    public static final Supplier<RecipeSerializer<?>> RENDING_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("rending", RendingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> FORGING_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("forging", ForgingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> MIXING_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("mixing", MixingRecipe.Serializer::new);

    public static final Supplier<RecipeType<RendingRecipe>> RENDING_RECIPE_TYPE =
            RECIPE_TYPES.register("rending", () -> registerRecipeType("rending"));
    public static final Supplier<RecipeType<ForgingRecipe>> FORGING_RECIPE_TYPE =
            RECIPE_TYPES.register("forging", () -> registerRecipeType("forging"));
    public static final Supplier<RecipeType<MixingRecipe>> MIXING_RECIPE_TYPE =
            RECIPE_TYPES.register("mixing", () -> registerRecipeType("mixing"));

    public static <T extends Recipe<?>> RecipeType<T> registerRecipeType(final String identifier) {
        return new RecipeType<>() {
            public String toString() {
                return HeatedConstructs.MOD_ID + ":" + identifier;
            }
        };
    }

    public static void register(IEventBus eventBus) {
        RECIPE_SERIALIZERS.register(eventBus);
        RECIPE_TYPES.register(eventBus);
    }
}
