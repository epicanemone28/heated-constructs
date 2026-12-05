package asof.heated_constructs;

import asof.heated_constructs.blocks.SimpleConductiveBlock;
import asof.heated_constructs.blocks.SimpleConductivePillarBlock;
import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeBlock;
import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeBlockEntity;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBER;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBlock;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBER;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBlock;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID)
public class RegisterIndustryBlocks {

    public static EnumProperty<HeatLevel> heatLevelProperty = EnumProperty.create("heat",HeatLevel.class);

    public static DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(MODID);
    public static DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    static BlockBehaviour.Properties defaultMetalProperties =
        BlockBehaviour.Properties.ofFullCopy(Blocks.CUT_COPPER)
    ;

    public static DeferredBlock<ScarmetalSawBlock> SCARMETAL_SAW = BLOCKS.registerBlock("scarmetal_saw", ScarmetalSawBlock::new,defaultMetalProperties);
    public static DeferredBlock<CoalPoweredHeatGeneratorBlock> COAL_GENERATOR = BLOCKS.registerBlock("coal_generator", CoalPoweredHeatGeneratorBlock::new);
    public static DeferredBlock<BlastAlloyForgeBlock> BLAST_ALLOY_FORGE = BLOCKS.registerBlock("blast_alloy_forge", BlastAlloyForgeBlock::new);


    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOCK = BLOCKS.registerBlock("scarmetal_block",SimpleConductiveBlock::new);
    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_STRUCTS = BLOCKS.registerBlock("scarmetal_structs",SimpleConductiveBlock::new);
    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_PLATING = BLOCKS.registerBlock("scarmetal_plating",SimpleConductiveBlock::new);
    public static DeferredBlock<SimpleConductivePillarBlock> SCARMETAL_HEAT_CABLE = BLOCKS.registerBlock("scarmetal_heat_cable",SimpleConductivePillarBlock::new);

    public static Supplier<BlockEntityType<CoalPoweredHeatGeneratorBlockEntity>> COAL_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "coal_generator_block_entity",
            () -> BlockEntityType.Builder.of(
                    CoalPoweredHeatGeneratorBlockEntity::new,
                    COAL_GENERATOR.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<BlastAlloyForgeBlockEntity>> BLAST_ALLOY_FORGE_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "blast_alloy_forge_block_entity",
            () -> BlockEntityType.Builder.of(
                    BlastAlloyForgeBlockEntity::new,
                    BLAST_ALLOY_FORGE.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<ScarmetalSawBlockEntity>> SCARMETAL_SAW_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "scarmetal_saw_block_entity",
            () -> BlockEntityType.Builder.of(
                    ScarmetalSawBlockEntity::new,
                    SCARMETAL_SAW.get()
            ).build(null)
    );

    static {
        for(DeferredHolder<Block, ? extends Block> block : BLOCKS.getEntries()){
            BLOCK_ITEMS.registerSimpleBlockItem(block);
        }
    }

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(SCARMETAL_SAW_BLOCK_ENTITY.get(), ScarmetalSawBER::new);
        event.registerBlockEntityRenderer(COAL_GENERATOR_BLOCK_ENTITY.get(), CoalPoweredHeatGeneratorBER::new);
    }
}
