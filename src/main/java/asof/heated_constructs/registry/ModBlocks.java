package asof.heated_constructs.registry;

import asof.heated_constructs.network.heat.HeatLevel;
import asof.heated_constructs.content.block.pipe.OmniPipeBlock;
import asof.heated_constructs.content.block.conductive.SimpleConductiveBlock;
import asof.heated_constructs.content.block.conductive.SimpleConductiveTubeBlock;
import asof.heated_constructs.content.machine.forge.BlastAlloyForgeBlock;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlock;
import asof.heated_constructs.content.machine.mixer.MixerBlock;
import asof.heated_constructs.content.machine.nuclear.heater.CheatHeaterBlock;
import asof.heated_constructs.content.machine.nuclear.quencher.NuclearCheatQuencherBlock;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlock;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlock;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

public class ModBlocks {

    public static EnumProperty<HeatLevel> HEAT_LEVEL = EnumProperty.create("heat",HeatLevel.class);

    public static DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(MOD_ID);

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
    public static DeferredBlock<Block> PIPEWORK_BRICK_BLOCK = BLOCKS.registerBlock("pipework_bricks", Block::new, scarProps);
    public static DeferredBlock<Block> PIPEWORK_CRATE_BLOCK = BLOCKS.registerBlock("pipework_crate", Block::new, scarProps);

    public static DeferredBlock<CheatHeaterBlock> CHEAT_HEATER =
            BLOCKS.registerBlock("nuclear_cheat_heater", CheatHeaterBlock::new, scarProps);
    public static DeferredBlock<NuclearCheatQuencherBlock> CHEAT_QUENCHER =
            BLOCKS.registerBlock("nuclear_cheat_quencher", NuclearCheatQuencherBlock::new, scarProps);

    public static DeferredBlock<MixerBlock> MIXER =
            BLOCKS.registerBlock("mixer", MixerBlock::new, scarProps);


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

    static {
        for(DeferredHolder<Block, ? extends Block> block : BLOCKS.getEntries()){
            BLOCK_ITEMS.registerSimpleBlockItem(block);
        }
    }

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
    }
}
