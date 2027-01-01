package asof.heated_constructs.recipe.rending;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

public class ChancedOutput {

    public static ChancedOutput EMPTY = new ChancedOutput(ItemStack.EMPTY, 0);
    public static Codec<ChancedOutput> CODEC =
            RecordCodecBuilder.create(
                    instance ->
                            instance.group(
                                            ItemStack.CODEC
                                                    .fieldOf("item")
                                                    .forGetter(ChancedOutput::getStack),
                                            NeoForgeExtraCodecs.optionalFieldAlwaysWrite(
                                                            ExtraCodecs.POSITIVE_FLOAT,
                                                            "chance",
                                                            1.0f)
                                                    .forGetter(ChancedOutput::getChance))
                                    .apply(instance, ChancedOutput::new));
    public static StreamCodec<RegistryFriendlyByteBuf, ChancedOutput> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.STREAM_CODEC,
                    ChancedOutput::getStack,
                    ByteBufCodecs.FLOAT,
                    ChancedOutput::getChance,
                    ChancedOutput::new);
    private final ItemStack stack;
    private final float chance;

    public ChancedOutput(
            ItemStack stack,
            float chance
    ) {
        this.stack = stack;
        this.chance = chance;
    }

    public ItemStack getStack() {
        return stack.copy();
    }

    public float getChance() {
        return chance;
    }
}
