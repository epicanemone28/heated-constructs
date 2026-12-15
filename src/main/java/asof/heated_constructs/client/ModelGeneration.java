package asof.heated_constructs.client;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.RegisterIndustryBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;
import static net.minecraft.world.level.block.RotatedPillarBlock.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class ModelGeneration extends BlockStateProvider {

    public ExistingFileHelper fileHelper;
    private ArrayList<CreateVariantHelper> variantHelpers = new ArrayList<>();

    public ModelGeneration(PackOutput output, ExistingFileHelper existingFileHelper) {
        // Replace "examplemod" with your own mod id.
        super(output, MODID, existingFileHelper);

        fileHelper = existingFileHelper;
    }

    @Override
    protected void registerStatesAndModels() {



        CreateVariantHelper scarmetalVariants = createVariant(RegisterIndustryBlocks.SCARMETAL_BLOCK)
                .addTexture("all","scarmetal_block");

        getVariantBuilder(RegisterIndustryBlocks.SCARMETAL_BLOCK.get())
                .forAllStates((state)->scarmetalVariants.apply(state).build());

        CreateVariantHelper heatCableVariants = createVariant(RegisterIndustryBlocks.SCARMETAL_HEAT_CABLE)
                .addTexture("end","scarmetal_block")
                .addTexture("side","scarmetal_heat_cable")
        ;

        getVariantBuilder(RegisterIndustryBlocks.SCARMETAL_HEAT_CABLE.get())
                .forAllStates((state)->{
                    return (switch (state.getValue(AXIS)){
                        case X -> heatCableVariants.apply(state).rotationY(90);
                        case Y -> heatCableVariants.apply(state).rotationX(90);
                        case Z -> heatCableVariants.apply(state);
                    }).build();
                });

        createVariant(RegisterIndustryBlocks.SCARMETAL_SAW)
                .addTexture("side","depot_side")
                .addTexture("bottom","scarmetal_block")
                .addTexture("top","saw_depot_top")
        ;


    }


    public CreateVariantHelper createVariant(DeferredBlock<?> block){
        CreateVariantHelper helper = new CreateVariantHelper(this,block);
        this.variantHelpers.add(helper);
        return helper;
    }

    class CreateVariantHelper {

        ResourceLocation baseModelPath;
        ModelFile baseModel;

        DeferredBlock<?> block;
        BlockStateProvider provider;
        HashMap<HeatLevel,BlockModelBuilder> builders = new HashMap<>();

        public CreateVariantHelper(ModelGeneration provider, DeferredBlock<?> block){

            baseModelPath = block.getId();
            this.baseModel = new ModelFile.ExistingModelFile(baseModelPath.withPath("block/"+baseModelPath.getPath()),fileHelper);

            this.block = block;
            this.provider = provider;

            for(HeatLevel state : HeatLevel.values()) {
                String outPath = "block/heat/"+baseModelPath.getPath()+"_"+state.getSerializedName();

                Logger.getLogger("datagen_info").log(Level.INFO,outPath);
                var model = models().withExistingParent(outPath, baseModelPath);
                builders.put(state,model);
            }
        }

        public CreateVariantHelper addTexture(String key, String tex){
            for(HeatLevel state : HeatLevel.values()) {
                if(state == HeatLevel.UNHEATED) continue;
                builders.get(state).texture(key,provider.modLoc("block/heat/"+tex+"_"+state.getSerializedName()));
            }
            return this;
        }

        public ConfiguredModel.Builder<?> apply(BlockState state) {
            HeatLevel heatLevel = state.getValue(heatLevelProperty);
            return ConfiguredModel.builder().modelFile(this.builders.get(heatLevel));
        }
    }
}
