package asof.heated_constructs.registry;

import asof.heated_constructs.content.block.conductive.SimpleConductiveBlock;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

public class ModItems {

    public static DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(MOD_ID);
    public static DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOOM_ORE = BLOCKS.registerBlock("scarmetal_bloom_ore",SimpleConductiveBlock::new);
    public static DeferredBlock<Block> FUEL_BLOCK = BLOCKS.registerBlock("fuel_block",Block::new);

    public static DeferredItem<BlockItem> SCARMETAL_BLOOM_ORE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(SCARMETAL_BLOOM_ORE);
    public static DeferredItem<BlockItem> FUEL_BLOCK_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(FUEL_BLOCK);

    public static DeferredItem<Item> SCARMETAL_BLOOM_ITEM = ITEMS.registerSimpleItem("scarmetal_bloom");
    public static DeferredItem<Item> FUEL = ITEMS.registerSimpleItem("fuel");

    static {
        ITEMS.registerSimpleItem("raw_hotdog", new Item.Properties().food(
                new FoodProperties.Builder().nutrition(4).saturationModifier(0.4f)
                    .effect(()->new MobEffectInstance(MobEffects.HUNGER.getDelegate(),9*20),0.5f).build()
        ));
        ITEMS.registerSimpleItem("burnt_hotdog", new Item.Properties().food(
                new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f)
                    .effect(()->new MobEffectInstance(MobEffects.WITHER.getDelegate(),80),1).build()
        ));
        ITEMS.registerSimpleItem("boiled_hotdog", new Item.Properties().food(
                new FoodProperties.Builder().nutrition(8).saturationModifier(0.6f).build()
        ));
        ITEMS.registerSimpleItem("cut_loaf", new Item.Properties().food(
                new FoodProperties.Builder().nutrition(5).saturationModifier(0.6f).build()
        ));
        ITEMS.registerSimpleItem("passable_hotdog", new Item.Properties().food(
                new FoodProperties.Builder().nutrition(16).saturationModifier(0.8f).build()
        ));
    }

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
