package asof.heated_constructs.recipe.forging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

public class WeightedIngredient {
    public static WeightedIngredient EMPTY = new WeightedIngredient(Ingredient.EMPTY, 0, 1);
    public static Codec<WeightedIngredient> CODEC =
            RecordCodecBuilder.create(
                    instance ->
                            instance.group(
                                            Ingredient.MAP_CODEC_NONEMPTY.forGetter(
                                                    WeightedIngredient::getIngredient),
                                            NeoForgeExtraCodecs.optionalFieldAlwaysWrite(
                                                            Codec.doubleRange(0, 1),
                                                            "min_fraction",
                                                            0.0)
                                                    .forGetter(WeightedIngredient::getMinFraction),
                                            NeoForgeExtraCodecs.optionalFieldAlwaysWrite(
                                                            Codec.doubleRange(0, 1),
                                                            "max_fraction",
                                                            1.0)
                                                    .forGetter(WeightedIngredient::getMaxFraction))
                                    .apply(instance, WeightedIngredient::new));
    public static StreamCodec<RegistryFriendlyByteBuf, WeightedIngredient> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC,
                    WeightedIngredient::getIngredient,
                    ByteBufCodecs.DOUBLE,
                    WeightedIngredient::getMinFraction,
                    ByteBufCodecs.DOUBLE,
                    WeightedIngredient::getMaxFraction,
                    WeightedIngredient::new);
    public final double minFraction;
    public final double maxFraction;
    public Ingredient ingredient;

    public WeightedIngredient(
            Ingredient ingredient,
            double minFraction,
            double maxFraction
    ) {
        this.ingredient = ingredient;
        this.minFraction = minFraction;
        this.maxFraction = maxFraction;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public double getMinFraction() {
        return minFraction;
    }

    public double getMaxFraction() {
        return maxFraction;
    }
}
