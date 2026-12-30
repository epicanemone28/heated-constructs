package asof.heated_constructs.datagen;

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

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class ModDataGenerators {

    private ModDataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper fileHelper = event.getExistingFileHelper();

        // Server data
        generator.addProvider(
                event.includeServer(),
                new TagsAndFuelsProvider(output)
        );

        generator.addProvider(
                event.includeServer(),
                new RecipeDataProvider(output)
        );

        // Client assets
        generator.addProvider(
                event.includeClient(),
                new EnglishLanguageProvider(output)
        );

        generator.addProvider(
                event.includeClient(),
                new BlockAssetsProvider(output, fileHelper)
        );

        generator.addProvider(
                event.includeClient(),
                new ItemModelMaker(output, MOD_ID, fileHelper)
        );
    }
}
