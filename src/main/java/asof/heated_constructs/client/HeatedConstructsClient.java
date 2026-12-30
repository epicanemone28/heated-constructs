package asof.heated_constructs.client;

import asof.heated_constructs.datagen.BlockAssetsProvider;
import asof.heated_constructs.datagen.EnglishLanguageProvider;
import asof.heated_constructs.datagen.ItemModelMaker;
import asof.heated_constructs.datagen.PercentageFontProvider;
import asof.heated_constructs.datagen.RecipeDataProvider;
import asof.heated_constructs.datagen.TagsAndFuelsProvider;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static asof.heated_constructs.HeatedConstructs.MODID;

/**
 * Registers the resource pack and data pack providers for the 1.21.1 data launcher.
 * Both sides use the physical client, even when only server data is requested.
 */
@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class HeatedConstructsClient {

    /**
     * Registers every provider on each run so the generator can retain cached files
     * belonging to the other side. Block models must be declared before item models
     * look up their parents through the shared file helper.
     *
     * @param event supplies the output directory and the requested pack types
     */
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event){
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper fileHelper = event.getExistingFileHelper();
        generator.addProvider(event.includeServer(), new TagsAndFuelsProvider(output));
        generator.addProvider(event.includeServer(), new RecipeDataProvider(output));
        generator.addProvider(event.includeClient(), new EnglishLanguageProvider(output));
        generator.addProvider(event.includeClient(), new PercentageFontProvider(output));
        generator.addProvider(event.includeClient(), new BlockAssetsProvider(output, fileHelper));
        generator.addProvider(event.includeClient(), new ItemModelMaker(output, MODID, fileHelper));
    }
}
