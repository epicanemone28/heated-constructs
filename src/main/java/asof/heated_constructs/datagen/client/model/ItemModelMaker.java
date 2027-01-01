package asof.heated_constructs.datagen.client.model;

import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.registry.ModFluids;
import asof.heated_constructs.registry.ModItems;

import net.minecraft.data.PackOutput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Map;
import java.util.Set;

public class ItemModelMaker extends ItemModelProvider {

    private static final Set<String> CUSTOM_ITEM_MODELS = Set.of("scarmetal_saw", "shunt_depot");

    private static final Map<String, String> BLOCK_MODEL_OVERRIDES =
            Map.of("blast_alloy_forge", "blast_alloy_forge_closed");

    public ItemModelMaker(
            PackOutput output,
            String modid,
            ExistingFileHelper existingFileHelper
    ) {
        super(output, modid, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        registerFlatItemModels();
        registerBlockItemModels();
        registerFluidItemModels();
    }

    private void registerFlatItemModels() {
        for (DeferredHolder<Item, ? extends Item> holder : ModItems.ITEMS.getEntries()) {
            Item item = holder.get();

            if (item instanceof BlockItem) {
                continue;
            }

            if (CUSTOM_ITEM_MODELS.contains(holder.getId().getPath())) {
                continue;
            }

            basicItem(item);
        }
    }

    private void registerBlockItemModels() {
        for (DeferredHolder<Block, ? extends Block> holder : ModBlocks.BLOCKS.getEntries()) {
            String name = holder.getId().getPath();

            if (CUSTOM_ITEM_MODELS.contains(name)) {
                continue;
            }

            
            String parent = BLOCK_MODEL_OVERRIDES.getOrDefault(name, name);

            withExistingParent(name, modLoc("block/" + parent));
        }
    }

    private void registerFluidItemModels() {
        basicItem(ModFluids.HOTDOG_WATER_BUCKET.get());
    }
}
