package asof.heated_constructs.recipe.forging;

import static asof.heated_constructs.registry.ModRecipes.FORGING_RECIPE_SERIALIZER;
import static asof.heated_constructs.registry.ModRecipes.FORGING_RECIPE_TYPE;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

import java.util.*;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ForgingRecipe implements Recipe<RatioedRecipeInput> {

    private final List<WeightedIngredient> ingredientRatios;
    private final ItemStack result;
    private final double outputMult;
    private ItemStack waste = null;

    public ForgingRecipe(
            List<WeightedIngredient> ingredientRatios,
            Double outputMult,
            ItemStack result,
            Optional<ItemStack> waste
    ) {
        this.ingredientRatios = ingredientRatios;
        this.outputMult = outputMult;
        this.result = result;
        waste.ifPresent(itemStack -> this.waste = itemStack);
    }

    @Override
    public boolean matches(
            RatioedRecipeInput input,
            Level level
    ) {
        for (WeightedIngredient ing : ingredientRatios) {
            if (input.getSlotMatchCount(ing) == 0) {
                return false;
            }
        }
        return true;
    }

    public double probability(List<ItemStack> items) {
        double successChance = 1;
        List<ItemStack> availableStacks = new ArrayList<>(items);
        HashMap<WeightedIngredient, Integer> tallies = new HashMap<>();

        int totalItems = 0;
        for (ItemStack item : availableStacks) {
            totalItems += item.getCount();
        }

        for (WeightedIngredient ing : this.ingredientRatios) {
            int tally = 0;
            Iterator<ItemStack> iterator = availableStacks.iterator();
            while (iterator.hasNext()) {
                ItemStack stack = iterator.next();
                if (ing.ingredient.test(stack)) {
                    tally += stack.getCount();
                    iterator.remove();
                }
            }
            double fraction = (double) tally / totalItems;
            if (fraction > ing.maxFraction) {
                successChance *= 0.75 / Math.pow(1 + Math.abs(ing.maxFraction - fraction), 15);
            }
            if (fraction < ing.minFraction) {
                successChance *= 0.75 / Math.pow(1 + Math.abs(ing.minFraction - fraction), 15);
            }
            tallies.put(ing, tally);
        }

        return successChance;
    }

    public List<ItemStack> process(List<ItemStack> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        double successChance = probability(items);

        ItemStack waste = this.waste;
        if (this.waste == null) {
            waste = new ItemStack(Items.COBWEB);
        }
        NonNullList<ItemStack> outputs = NonNullList.withSize(items.size(), ItemStack.EMPTY);

        int totalItems = 0;

        for (ItemStack item : items) {
            totalItems += item.getCount();
        }

        int resultItems = (int) (totalItems * this.outputMult);

        ItemStack result = this.result;
        if (Math.random() > successChance) {
            result = new ItemStack(Items.DIRT, 1);
        }

        int baseItemsPerSlot = Math.floorDiv(resultItems, items.size());
        int remainderItems = resultItems - baseItemsPerSlot * items.size();

        for (int i = 0; i < outputs.size(); i++) {
            int count = baseItemsPerSlot;
            if (i < remainderItems) {
                count++;
            }

            if (count > 0) {
                outputs.set(i, result.copyWithCount(count));
            }
        }

        return outputs;
    }

    @Override
    public ItemStack assemble(
            RatioedRecipeInput input,
            HolderLookup.Provider registries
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
        return this.result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FORGING_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return FORGING_RECIPE_TYPE.get();
    }

    // getters primarily for serializer use
    public List<WeightedIngredient> getIngredientsAsList() {
        return ingredientRatios;
    }

    public double getOutputMult() {
        return outputMult;
    }

    public ItemStack getRawResult() {
        return result;
    }

    public Optional<ItemStack> getRawWasteAsOptional() {
        return Optional.ofNullable(this.waste);
    }

    public static class Serializer implements RecipeSerializer<ForgingRecipe> {
        public final MapCodec<ForgingRecipe> CODEC =
                RecordCodecBuilder.mapCodec(
                        instance ->
                                instance.group(
                                                WeightedIngredient.CODEC
                                                        .listOf()
                                                        .fieldOf("ingredients")
                                                        .forGetter(
                                                                ForgingRecipe
                                                                        ::getIngredientsAsList),
                                                NeoForgeExtraCodecs.optionalFieldAlwaysWrite(
                                                                Codec.doubleRange(0, 8),
                                                                "output_mult",
                                                                1.0)
                                                        .forGetter(ForgingRecipe::getOutputMult),
                                                ItemStack.CODEC
                                                        .fieldOf("result")
                                                        .forGetter(ForgingRecipe::getRawResult),
                                                ItemStack.CODEC
                                                        .optionalFieldOf("waste")
                                                        .forGetter(
                                                                ForgingRecipe
                                                                        ::getRawWasteAsOptional))
                                        .apply(instance, ForgingRecipe::new));

        public final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        private static ForgingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {

            int ingredientCount = buffer.readVarInt();
            List<WeightedIngredient> weightedIngredients =
                    NonNullList.withSize(ingredientCount, WeightedIngredient.EMPTY);
            weightedIngredients.replaceAll((ignored) -> WeightedIngredient.STREAM_CODEC.decode(buffer));

            Double outputMult = buffer.readDouble();

            ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);

            ItemStack waste = null;
            if (buffer.readBoolean()) {
                waste = ItemStack.STREAM_CODEC.decode(buffer);
            }

            return new ForgingRecipe(weightedIngredients, outputMult, result, Optional.ofNullable(waste));
        }

        private static void toNetwork(
                RegistryFriendlyByteBuf buffer,
                ForgingRecipe recipe
        ) {
            List<WeightedIngredient> ingredients = recipe.getIngredientsAsList();
            buffer.writeVarInt(ingredients.size());
            for (WeightedIngredient ingredient : ingredients) {
                WeightedIngredient.STREAM_CODEC.encode(buffer, ingredient);
            }

            buffer.writeDouble(recipe.outputMult);
            ItemStack.STREAM_CODEC.encode(buffer, recipe.result);

            boolean includeWaste = recipe.waste != null;
            buffer.writeBoolean(includeWaste);
            if (includeWaste) {
                ItemStack.STREAM_CODEC.encode(buffer, recipe.waste);
            }
        }

        @Override
        public MapCodec<ForgingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
