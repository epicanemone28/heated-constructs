package asof.heated_constructs;

import asof.heated_constructs.blocks.SimpleConductiveBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static asof.heated_constructs.HeatedConstructs.MODID;

public class RegisterMaterials {

    public static DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(MODID);
    public static DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOOM_ORE = BLOCKS.registerBlock("scarmetal_bloom_ore",SimpleConductiveBlock::new);
    public static DeferredBlock<Block> FUEL_BLOCK = BLOCKS.registerBlock("fuel_block",Block::new);

    public static DeferredItem<BlockItem> SCARMETAL_BLOOM_ORE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(SCARMETAL_BLOOM_ORE);
    public static DeferredItem<BlockItem> FUEL_BLOCK_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(FUEL_BLOCK);

    public static DeferredItem<Item> SCARMETAL_BLOOM_ITEM = ITEMS.registerSimpleItem("scarmetal_bloom");
    public static DeferredItem<Item> FUEL = ITEMS.registerSimpleItem("fuel");

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
