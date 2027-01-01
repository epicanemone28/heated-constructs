package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.content.block.ConveyorBeltBlock;
import asof.heated_constructs.content.block.conductive.SimpleConductiveBlock;
import asof.heated_constructs.content.block.conductive.SimpleConductiveTubeBlock;
import asof.heated_constructs.content.block.pipe.PipeJunctionBlock;
import asof.heated_constructs.content.block.pipe.PipeworksBlock;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlock;
import asof.heated_constructs.content.machine.forge.BlastAlloyForgeBlock;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlock;
import asof.heated_constructs.content.machine.mixer.MixerBlock;
import asof.heated_constructs.content.machine.nuclear.heater.CheatHeaterBlock;
import asof.heated_constructs.content.machine.nuclear.quencher.NuclearCheatQuencherBlock;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlock;
import asof.heated_constructs.network.heat.HeatLevel;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HeatedConstructs.MOD_ID);

    public static final EnumProperty<HeatLevel> HEAT_LEVEL = EnumProperty.create("heat", HeatLevel.class);

    // Resource blocks

    public static final DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOOM_ORE =
            register(
                    "scarmetal_bloom_ore",
                    SimpleConductiveBlock::new,
                    BlockBehaviour.Properties.of());

    public static final DeferredBlock<Block> FUEL_BLOCK =
            register("fuel_block", Block::new, BlockBehaviour.Properties.of());

    // Building blocks

    public static final DeferredBlock<Block> HYPERDUCTILE_GLASS =
            register(
                    "hyperductile_glass",
                    Block::new,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_STAINED_GLASS)
                            .strength(0.75F, 10.0F));

    public static final DeferredBlock<Block> PIPEWORK_BRICK_BLOCK = register("pipework_bricks", Block::new);

    public static final DeferredBlock<Block> PIPEWORK_CRATE_BLOCK = register("pipework_crate", Block::new);

    // Pipeworks

    public static final DeferredBlock<PipeworksBlock> PIPEWORKS = register("pipeworks", PipeworksBlock::new);

    public static final DeferredBlock<PipeJunctionBlock> PIPE_JUNCTION = register("pipe_junction", PipeJunctionBlock::new);

    public static final DeferredBlock<VisibleFluidTubeBlock> PIPEWORKS_TUBE_BLOCK =
            register("pipeworks_tube", VisibleFluidTubeBlock::new);

    // Conductive blocks

    public static final DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOCK =
            register("scarmetal_block", SimpleConductiveBlock::new);

    public static final DeferredBlock<SimpleConductiveBlock> SCARMETAL_PLATING =
            register("scarmetal_plating", SimpleConductiveBlock::new);

    public static final DeferredBlock<SimpleConductiveTubeBlock> SCARMETAL_HEAT_CABLE =
            register("scarmetal_heat_cable", SimpleConductiveTubeBlock::new);

    public static final DeferredBlock<SimpleConductiveBlock> SCARMETAL_STRUCTS =
            register(
                    "scarmetal_structs",
                    SimpleConductiveBlock::new,
                    transparentScarmetalProperties());

    // Machines

    public static final DeferredBlock<ConveyorBeltBlock> CONVEYOR_BELT =
            register("conveyor_belt", ConveyorBeltBlock::new);

    public static final DeferredBlock<MixerBlock> MIXER = register("mixer", MixerBlock::new);

    public static final DeferredBlock<CoalPoweredHeatGeneratorBlock> COAL_GENERATOR =
            register("coal_generator", CoalPoweredHeatGeneratorBlock::new);

    public static final DeferredBlock<ScarmetalSawBlock> SCARMETAL_SAW =
            register("scarmetal_saw", ScarmetalSawBlock::new);

    public static final DeferredBlock<ShuntDepotBlock> SHUNT_DEPOT = register("shunt_depot", ShuntDepotBlock::new);

    public static final DeferredBlock<BlastAlloyForgeBlock> BLAST_ALLOY_FORGE =
            register("blast_alloy_forge", BlastAlloyForgeBlock::new);

    // Nuclear machines

    public static final DeferredBlock<CheatHeaterBlock> CHEAT_HEATER =
            register("nuclear_cheat_heater", CheatHeaterBlock::new);

    public static final DeferredBlock<NuclearCheatQuencherBlock> CHEAT_QUENCHER =
            register("nuclear_cheat_quencher", NuclearCheatQuencherBlock::new);

    private ModBlocks() {}

    private static <T extends Block> DeferredBlock<T> register(
            String name,
            Function<BlockBehaviour.Properties, T> factory
    ) {
        return register(name, factory, scarmetalProperties());
    }

    private static <T extends Block> DeferredBlock<T> register(
            String name,
            Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties
    ) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, properties);
        ModItems.ITEMS.registerSimpleBlockItem(block);

        return block;
    }

    private static BlockBehaviour.Properties scarmetalProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.CUT_COPPER)
                .strength(2.0F, 20.0F)
                .instrument(NoteBlockInstrument.DIDGERIDOO);
    }

    private static BlockBehaviour.Properties transparentScarmetalProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_GRATE)
                .strength(2.0F, 20.0F)
                .instrument(NoteBlockInstrument.DIDGERIDOO);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
