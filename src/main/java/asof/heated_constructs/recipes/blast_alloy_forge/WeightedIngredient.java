package asof.heated_constructs.recipes.blast_alloy_forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

public class WeightedIngredient {
    public static WeightedIngredient EMPTY = new WeightedIngredient(Ingredient.EMPTY,1);
    public Ingredient ingredient;

    public Ingredient getIngredient() {
        return ingredient;
    }

    public double weight;
    public double getWeight() {
        return weight;
    }

    WeightedIngredient(Ingredient ingredient, double weight){
        this.ingredient = ingredient;
        this.weight = weight;
    }

    public static Codec<WeightedIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.MAP_CODEC_NONEMPTY.forGetter(WeightedIngredient::getIngredient),
            NeoForgeExtraCodecs.optionalFieldAlwaysWrite(Codec.DOUBLE
                    .validate((v)->v>=0?DataResult.success(v):DataResult.error(()->"")),
                    "weight", 1.0
            ).forGetter(WeightedIngredient::getWeight)
    ).apply(instance,WeightedIngredient::new));

    public static StreamCodec<RegistryFriendlyByteBuf,WeightedIngredient> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC,
            WeightedIngredient::getIngredient,
            ByteBufCodecs.DOUBLE,
            WeightedIngredient::getWeight,
            WeightedIngredient::new
    );
}
