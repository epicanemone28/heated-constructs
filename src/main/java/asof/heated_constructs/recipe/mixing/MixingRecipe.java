package asof.heated_constructs.recipe.mixing;

import static asof.heated_constructs.registry.ModRecipes.MIXING_RECIPE_SERIALIZER;
import static asof.heated_constructs.registry.ModRecipes.MIXING_RECIPE_TYPE;

import asof.heated_constructs.recipe.rending.ChancedOutput;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MixingRecipe implements Recipe<DampRecipeInput> {

    // either can be empty. always 1:1 processing
    private final Fluid inputFluid;
    private final Fluid outputFluid;

    /*
    the minimum is a hard minimum for the recipe to start, but
    the maximum is just the point where the fluid output rate won't increase anymore
    neither has anything to do with the item output rate
     */
    private final double minFlow;
    private final double maxFlow;
    private final List<SizedIngredient> ingredients;
    private final List<ChancedOutput> results;
    private int duration;

    public MixingRecipe(
            Fluid inputFluid,
            Fluid outputFluid,
            double minInput,
            double maxInput,
            int duration,
            List<SizedIngredient> ingredients,
            List<ChancedOutput> results
    ) {
        this.inputFluid = inputFluid;
        this.outputFluid = outputFluid;
        this.minFlow = minInput;
        this.maxFlow = maxInput;
        this.duration = duration;
        this.ingredients = ingredients;
        this.results = results;
    }

    @Override
    public boolean matches(
            DampRecipeInput input,
            Level level
    ) {
        return input.inputFluid == this.inputFluid && allocate(input, false);
    }

    public boolean consume(DampRecipeInput input) {
        return input.inputFluid == this.inputFluid && allocate(input, true);
    }

    // Reserve each ingredient before considering the next one. Overlapping tags
    // must not claim the same items twice or partially consume a failed batch.
    private boolean allocate(
            DampRecipeInput input,
            boolean consume
    ) {
        int[] reserved = new int[input.size()];
        for (SizedIngredient ingredient : ingredients) {
            int slot = 0;
            while (slot < input.size()) {
                ItemStack stack = input.getItem(slot);
                if (stack.getCount() - reserved[slot] >= ingredient.count()
                        && ingredient.test(stack)) {
                    break;
                }
                slot++;
            }
            if (slot == input.size()) {
                return false;
            }
            reserved[slot] += ingredient.count();
        }
        if (consume) {
            for (int slot = 0; slot < reserved.length; slot++) {
                if (reserved[slot] > 0) {
                    input.getItem(slot).shrink(reserved[slot]);
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(
            DampRecipeInput input,
            HolderLookup.Provider registries
    ) {
        return null;
    }

    public NonNullList<ItemStack> getRandomOutputs() {
        NonNullList<ItemStack> results = NonNullList.create();

        for (ChancedOutput output : this.results) {
            if (Math.random() <= output.getChance()) {
                results.add(output.getStack());
            }
        }

        return results;
    }

    @Override
    public boolean canCraftInDimensions(
            int i,
            int i1
    ) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider provider) {
        return this.results.isEmpty() ? ItemStack.EMPTY : this.results.getFirst().getStack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MIXING_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MIXING_RECIPE_TYPE.get();
    }

    // getters primarily for serializer use

    public double getMaxFlow() {
        return maxFlow;
    }

    public double getMinFlow() {
        return minFlow;
    }

    public int getDuration() {
        return duration;
    }

    public Fluid getInputFluid() {
        return inputFluid;
    }

    public Fluid getOutputFluid() {
        return outputFluid;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    public List<SizedIngredient> getSizedIngredients() {
        return ingredients;
    }

    public List<ChancedOutput> getResults() {
        return results;
    }

    public static class Serializer implements RecipeSerializer<MixingRecipe> {
        public final MapCodec<MixingRecipe> CODEC =
                RecordCodecBuilder.mapCodec(
                        instance ->
                                instance.group(
                                                BuiltInRegistries.FLUID
                                                        .byNameCodec()
                                                        .optionalFieldOf(
                                                                "input_fluid", Fluids.EMPTY)
                                                        .forGetter(MixingRecipe::getInputFluid),
                                                BuiltInRegistries.FLUID
                                                        .byNameCodec()
                                                        .optionalFieldOf(
                                                                "output_fluid", Fluids.EMPTY)
                                                        .forGetter(MixingRecipe::getOutputFluid),
                                                Codec.DOUBLE
                                                        .fieldOf("minimum_flow")
                                                        .forGetter(MixingRecipe::getMinFlow),
                                                Codec.DOUBLE
                                                        .fieldOf("maximum_flow")
                                                        .forGetter(MixingRecipe::getMaxFlow),
                                                Codec.INT
                                                        .optionalFieldOf("duration", 200)
                                                        .forGetter(MixingRecipe::getDuration),
                                                SizedIngredient.FLAT_CODEC
                                                        .listOf()
                                                        .fieldOf("ingredients")
                                                        .forGetter(
                                                                MixingRecipe::getSizedIngredients),
                                                ChancedOutput.CODEC
                                                        .listOf()
                                                        .fieldOf("results")
                                                        .forGetter(MixingRecipe::getResults))
                                        .apply(instance, MixingRecipe::new));

        public final StreamCodec<RegistryFriendlyByteBuf, MixingRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        private static MixingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {

            Fluid inFluid = ByteBufCodecs.registry(Registries.FLUID).decode(buffer);
            Fluid outFluid = ByteBufCodecs.registry(Registries.FLUID).decode(buffer);

            double minFlow = buffer.readDouble();
            double maxFlow = buffer.readDouble();

            int duration = buffer.readInt();

            int ingredientCount = buffer.readVarInt();
            List<SizedIngredient> ingredients = new ArrayList<>();
            for (int i = 0; i < ingredientCount; i++) {
                ingredients.add(SizedIngredient.STREAM_CODEC.decode(buffer));
            }

            int resultCount = buffer.readVarInt();
            List<ChancedOutput> results = new ArrayList<>();
            for (int i = 0; i < resultCount; i++) {
                results.add(ChancedOutput.STREAM_CODEC.decode(buffer));
            }

            return new MixingRecipe(inFluid, outFluid, minFlow, maxFlow, duration, ingredients, results);
        }

        private static void toNetwork(
                RegistryFriendlyByteBuf buffer,
                MixingRecipe recipe
        ) {

            ByteBufCodecs.registry(Registries.FLUID).encode(buffer, recipe.getInputFluid());
            ByteBufCodecs.registry(Registries.FLUID).encode(buffer, recipe.getOutputFluid());

            buffer.writeDouble(recipe.minFlow);
            buffer.writeDouble(recipe.maxFlow);

            buffer.writeInt(recipe.duration);

            List<SizedIngredient> ingredients = recipe.getSizedIngredients();

            buffer.writeVarInt(ingredients.size());
            for (SizedIngredient ingredient : ingredients) {
                SizedIngredient.STREAM_CODEC.encode(buffer, ingredient);
            }

            List<ChancedOutput> results = recipe.getResults();

            buffer.writeVarInt(results.size());
            for (ChancedOutput result : results) {
                ChancedOutput.STREAM_CODEC.encode(buffer, result);
            }
        }

        @Override
        public MapCodec<MixingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MixingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
