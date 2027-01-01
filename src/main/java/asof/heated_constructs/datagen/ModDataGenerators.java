package asof.heated_constructs.datagen;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.datagen.client.lang.EnglishLanguageProvider;
import asof.heated_constructs.datagen.client.model.BlockAssetsProvider;
import asof.heated_constructs.datagen.client.model.ItemModelMaker;
import asof.heated_constructs.datagen.server.recipe.RecipeDataProvider;
import asof.heated_constructs.datagen.server.tag.TagsAndFuelsProvider;

import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID, value = Dist.CLIENT)
public final class ModDataGenerators {

    private ModDataGenerators() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        registerServerProviders(event);
        registerClientProviders(event);
    }

    private static void registerServerProviders(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        boolean enabled = event.includeServer();

        generator.addProvider(enabled, new TagsAndFuelsProvider(output));
        generator.addProvider(enabled, new RecipeDataProvider(output));
    }

    private static void registerClientProviders(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper fileHelper = event.getExistingFileHelper();
        boolean enabled = event.includeClient();

        generator.addProvider(enabled, new EnglishLanguageProvider(output));
        generator.addProvider(enabled, new BlockAssetsProvider(output, fileHelper));
        generator.addProvider(enabled, new ItemModelMaker(output, HeatedConstructs.MOD_ID, fileHelper));
    }
}
