package asof.heated_constructs.client.model_datagen;

import asof.heated_constructs.RegisterMaterials;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ItemModelMaker extends ItemModelProvider {
    public ItemModelMaker(PackOutput output, String modid, ExistingFileHelper existingFileHelper) {
        super(output, modid, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        for (DeferredHolder<Item, ? extends Item> item : RegisterMaterials.ITEMS.getEntries()) {
            this.basicItem(item.get());
        }
        for (DeferredHolder<Block, ? extends Block> block : RegisterMaterials.BLOCKS.getEntries()) {
            this.simpleBlockItem(block.get());
        }
    }
}
