package asof.heated_constructs.datagen.client.model;

import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.registry.ModFluids;
import asof.heated_constructs.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Generates flat item models and block item parents. The saw and depot keep
 * their custom item geometry, and the forge uses its closed model.
 */
public class ItemModelMaker extends ItemModelProvider {
    /**
     * @param output shared pack output supplied by the data generator
     * @param modid namespace for generated models
     * @param existingFileHelper resolves hand-authored and generated parents
     */
    public ItemModelMaker(PackOutput output, String modid, ExistingFileHelper existingFileHelper) {
        super(output, modid, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        for (DeferredHolder<Item, ? extends Item> item : ModItems.ITEMS.getEntries()) {
            this.basicItem(item.get());
        }
        basicItem(ModFluids.HOTDOG_WATER_BUCKET.get());
        for (DeferredHolder<Block, ? extends Block> block : ModItems.BLOCKS.getEntries()) {
            blockParent(block.getId().getPath());
        }
        for (DeferredHolder<Block, ? extends Block> block : ModBlocks.BLOCKS.getEntries()) {
            String name = block.getId().getPath();
            // These two items have hand-authored geometry independent of the block.
            if (name.equals("scarmetal_saw") || name.equals("shunt_depot")) {
                continue;
            }
            blockParent(name);
        }
    }

    private void blockParent(String name) {
        String parent = name.equals("blast_alloy_forge") ? name + "_closed" : name;
        var model = modLoc("block/" + parent);
        withExistingParent(name, model);
    }
}
