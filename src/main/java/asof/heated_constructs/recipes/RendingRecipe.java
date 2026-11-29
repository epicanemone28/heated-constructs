package asof.heated_constructs.recipes;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;

public class RendingRecipe implements Recipe<SingleRecipeInput> {

    private final SizedIngredient ingredient;
    private final NonNullList<ChancedOutput> outputList;

    public SizedIngredient getIngredient() {
        return ingredient;
    }

    public NonNullList<ChancedOutput> getOutputList() {
        return outputList;
    }

    public RendingRecipe(SizedIngredient ingredient, NonNullList<ChancedOutput> outputList){
        this.ingredient = ingredient;
        this.outputList = outputList;
    }

    @Override
    public boolean matches(SingleRecipeInput singleRecipeInput, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput singleRecipeInput, HolderLookup.Provider provider) {
        return null;
    }

    @Override
    public boolean canCraftInDimensions(int i, int i1) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider provider) {
        return null;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return null;
    }

    @Override
    public RecipeType<?> getType() {
        return null;
    }

    public static class Serializer implements RecipeSerializer<RendingRecipe> {
        public final MapCodec<RendingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance->instance.group(
                SizedIngredient.FLAT_CODEC.fieldOf("ingredient").forGetter(RendingRecipe::getIngredient),
                ChancedOutput.CODEC.listOf().fieldOf("results").flatXmap(outputs->{
                    ChancedOutput[] outputsList = outputs.toArray(ChancedOutput[]::new);
                    if(outputsList.length == 0) return DataResult.error(()->"Can't have a recipe with no outputs!");
                    return DataResult.success(NonNullList.of(ChancedOutput.EMPTY,outputsList));
                },DataResult::success
            ).forGetter(RendingRecipe::getOutputList)
        ).apply(instance,RendingRecipe::new));

        @Override
        public MapCodec<RendingRecipe> codec() {
            return null;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RendingRecipe> streamCodec() {
            return null;
        }
    }
}
