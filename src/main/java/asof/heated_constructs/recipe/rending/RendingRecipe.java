package asof.heated_constructs.recipe.rending;

import static asof.heated_constructs.registry.ModRecipes.RENDING_RECIPE_SERIALIZER;
import static asof.heated_constructs.registry.ModRecipes.RENDING_RECIPE_TYPE;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RendingRecipe implements Recipe<SingleRecipeInput> {

    private final SizedIngredient ingredient;
    private final NonNullList<ChancedOutput> outputList;

    public RendingRecipe(
            SizedIngredient ingredient,
            NonNullList<ChancedOutput> outputList
    ) {
        this.ingredient = ingredient;
        this.outputList = outputList;
    }

    public SizedIngredient getIngredient() {
        return ingredient;
    }

    public NonNullList<ChancedOutput> getOutputList() {
        return outputList;
    }

    @Override
    public boolean matches(
            SingleRecipeInput singleRecipeInput,
            Level level
    ) {
        return this.ingredient.test(singleRecipeInput.getItem(0));
    }

    public NonNullList<ItemStack> getRandomOutputs() {
        NonNullList<ItemStack> results = NonNullList.create();

        for (ChancedOutput output : this.outputList) {
            if (Math.random() <= output.getChance()) {
                results.add(output.getStack());
            }
        }

        return results;
    }

    @Deprecated
    @Override
    public ItemStack assemble(
            SingleRecipeInput singleRecipeInput,
            HolderLookup.Provider provider
    ) {
        return null;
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
        return this.outputList.getFirst().getStack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RENDING_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RENDING_RECIPE_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<RendingRecipe> {
        public final MapCodec<RendingRecipe> CODEC =
                RecordCodecBuilder.mapCodec(
                        instance ->
                                instance.group(
                                                SizedIngredient.FLAT_CODEC
                                                        .fieldOf("ingredient")
                                                        .forGetter(RendingRecipe::getIngredient),
                                                ChancedOutput.CODEC
                                                        .listOf()
                                                        .fieldOf("results")
                                                        .flatXmap(
                                                                outputs -> {
                                                                    ChancedOutput[] outputsList =
                                                                            outputs.toArray(
                                                                                    ChancedOutput[]
                                                                                            ::new);
                                                                    if (outputsList.length == 0) {
                                                                        return DataResult.error(
                                                                                () ->
                                                                                        "Can't have a recipe with no outputs!");
                                                                    }
                                                                    return DataResult.success(
                                                                            NonNullList.of(
                                                                                    ChancedOutput
                                                                                            .EMPTY,
                                                                                    outputsList));
                                                                },
                                                                DataResult::success)
                                                        .forGetter(RendingRecipe::getOutputList))
                                        .apply(instance, RendingRecipe::new));

        public final StreamCodec<RegistryFriendlyByteBuf, RendingRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        private static RendingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            SizedIngredient ingredient = SizedIngredient.STREAM_CODEC.decode(buffer);

            int items = buffer.readVarInt();
            NonNullList<ChancedOutput> outputs = NonNullList.withSize(items, ChancedOutput.EMPTY);

            outputs.replaceAll((ignored) -> ChancedOutput.STREAM_CODEC.decode(buffer));

            return new RendingRecipe(ingredient, outputs);
        }

        private static void toNetwork(
                RegistryFriendlyByteBuf buffer,
                RendingRecipe recipe
        ) {

            SizedIngredient ingredient = recipe.getIngredient();
            SizedIngredient.STREAM_CODEC.encode(buffer, ingredient);

            NonNullList<ChancedOutput> outputs = recipe.getOutputList();
            buffer.writeVarInt(outputs.size());
            for (ChancedOutput output : outputs) {
                ChancedOutput.STREAM_CODEC.encode(buffer, output);
            }
        }

        @Override
        public MapCodec<RendingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RendingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
