package asof.heated_constructs;

import asof.heated_constructs.blocks.*;
import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeBlock;
import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeBlockEntity;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBER;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBlock;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.blocks.machines.nuclear_cheatheater.CheatHeaterBlock;
import asof.heated_constructs.blocks.machines.nuclear_cheatheater.CheatHeaterBlockEntity;
import asof.heated_constructs.blocks.machines.nuclear_cheatquencher.NuclearCheatQuencherBlock;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBER;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBlock;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBER;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBlock;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBlockEntity;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBER;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBlock;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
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

    static BlockBehaviour.Properties scarProps =
        BlockBehaviour.Properties.ofFullCopy(Blocks.CUT_COPPER)
            .destroyTime(2)
            .explosionResistance(20)
            .instrument(NoteBlockInstrument.DIDGERIDOO)
    ;
    static BlockBehaviour.Properties transparantScarmetal =
        BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_GRATE)
            .destroyTime(2)
            .explosionResistance(20)
            .instrument(NoteBlockInstrument.DIDGERIDOO)
    ;

    public static DeferredBlock<Block> HYPERDUCTILE_GLASS = BLOCKS.registerBlock("hyperductile_glass",Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_STAINED_GLASS).destroyTime(0.75f).explosionResistance(10)
    );

    public static DeferredBlock<Block> PIPEWORKS_BLOCK = BLOCKS.registerBlock("pipeworks", OmniPipeBlock::new,scarProps);
    public static DeferredBlock<VisibleFluidTubeBlock> PIPEWORKS_TUBE_BLOCK = BLOCKS.registerBlock("pipeworks_tube", VisibleFluidTubeBlock::new, scarProps);

    public static DeferredBlock<CheatHeaterBlock> CHEAT_HEATER =
            BLOCKS.registerBlock("nuclear_cheat_heater", CheatHeaterBlock::new, scarProps);
    public static DeferredBlock<NuclearCheatQuencherBlock> CHEAT_QUENCHER =
            BLOCKS.registerBlock("nuclear_cheat_quencher", NuclearCheatQuencherBlock::new, scarProps);


    public static DeferredBlock<CoalPoweredHeatGeneratorBlock> COAL_GENERATOR =
            BLOCKS.registerBlock("coal_generator", CoalPoweredHeatGeneratorBlock::new, scarProps);
    public static DeferredBlock<ScarmetalSawBlock> SCARMETAL_SAW =
            BLOCKS.registerBlock("scarmetal_saw", ScarmetalSawBlock::new, scarProps);
    public static DeferredBlock<ShuntDepotBlock> SHUNT_DEPOT =
            BLOCKS.registerBlock("shunt_depot", ShuntDepotBlock::new, scarProps);
    public static DeferredBlock<BlastAlloyForgeBlock> BLAST_ALLOY_FORGE =
            BLOCKS.registerBlock("blast_alloy_forge", BlastAlloyForgeBlock::new, scarProps);


    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOCK = BLOCKS.registerBlock("scarmetal_block",SimpleConductiveBlock::new,scarProps);
    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_STRUCTS = BLOCKS.registerBlock("scarmetal_structs",SimpleConductiveBlock::new, transparantScarmetal);
    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_PLATING = BLOCKS.registerBlock("scarmetal_plating",SimpleConductiveBlock::new,scarProps);
    public static DeferredBlock<SimpleConductiveTubeBlock> SCARMETAL_HEAT_CABLE = BLOCKS.registerBlock("scarmetal_heat_cable", SimpleConductiveTubeBlock::new,scarProps);

    public static Supplier<BlockEntityType<CoalPoweredHeatGeneratorBlockEntity>> COAL_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "coal_generator_block_entity",
            () -> BlockEntityType.Builder.of(
                    CoalPoweredHeatGeneratorBlockEntity::new,
                    COAL_GENERATOR.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<CheatHeaterBlockEntity>> CHEAT_HEATER_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "cheat_heater_block_entity",
            () -> BlockEntityType.Builder.of(
                    CheatHeaterBlockEntity::new,
                    CHEAT_HEATER.get()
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

    public static Supplier<BlockEntityType<ShuntDepotBlockEntity>> SHUNT_DEPOT_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "shunt_depot_block_entity",
            () -> BlockEntityType.Builder.of(
                    ShuntDepotBlockEntity::new,
                    SHUNT_DEPOT.get()
            ).build(null)
    );


    public static Supplier<BlockEntityType<VisibleFluidTubeBlockEntity>> VISIBLE_FLUID_TUBE_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "visible_fluid_tube_block_entity",
            () -> BlockEntityType.Builder.of(
                    VisibleFluidTubeBlockEntity::new,
                    PIPEWORKS_TUBE_BLOCK.get()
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
        event.registerBlockEntityRenderer(SHUNT_DEPOT_BLOCK_ENTITY.get(), ShuntDepotBER::new);
        event.registerBlockEntityRenderer(SCARMETAL_SAW_BLOCK_ENTITY.get(), ScarmetalSawBER::new);
        event.registerBlockEntityRenderer(COAL_GENERATOR_BLOCK_ENTITY.get(), CoalPoweredHeatGeneratorBER::new);
        event.registerBlockEntityRenderer(VISIBLE_FLUID_TUBE_BLOCK_ENTITY.get(), VisibleFluidTubeBER::new);
    }
}
