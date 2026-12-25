package asof.heated_constructs;

import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeBlockEntity;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBER;
import asof.heated_constructs.blocks.machines.coal_generator.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.blocks.machines.mixer.scarmetal_saw.MixerBER;
import asof.heated_constructs.blocks.machines.mixer.scarmetal_saw.MixerBlockEntity;
import asof.heated_constructs.blocks.machines.nuclear_cheatheater.CheatHeaterBlockEntity;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBER;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBER;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBlockEntity;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBER;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID)
public class RegisterBlockEntities {

    public static DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    public static Supplier<BlockEntityType<CoalPoweredHeatGeneratorBlockEntity>> COAL_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "coal_generator_block_entity",
            () -> BlockEntityType.Builder.of(
                    CoalPoweredHeatGeneratorBlockEntity::new,
                    RegisterIndustryBlocks.COAL_GENERATOR.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<CheatHeaterBlockEntity>> CHEAT_HEATER_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "cheat_heater_block_entity",
            () -> BlockEntityType.Builder.of(
                    CheatHeaterBlockEntity::new,
                    RegisterIndustryBlocks.CHEAT_HEATER.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<BlastAlloyForgeBlockEntity>> BLAST_ALLOY_FORGE_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "blast_alloy_forge_block_entity",
            () -> BlockEntityType.Builder.of(
                    BlastAlloyForgeBlockEntity::new,
                    RegisterIndustryBlocks.BLAST_ALLOY_FORGE.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<ScarmetalSawBlockEntity>> SCARMETAL_SAW_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "scarmetal_saw_block_entity",
            () -> BlockEntityType.Builder.of(
                    ScarmetalSawBlockEntity::new,
                    RegisterIndustryBlocks.SCARMETAL_SAW.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<MixerBlockEntity>> MIXER_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "mixer_block_entity",
            () -> BlockEntityType.Builder.of(
                    MixerBlockEntity::new,
                    RegisterIndustryBlocks.MIXER.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<ShuntDepotBlockEntity>> SHUNT_DEPOT_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "shunt_depot_block_entity",
            () -> BlockEntityType.Builder.of(
                    ShuntDepotBlockEntity::new,
                    RegisterIndustryBlocks.SHUNT_DEPOT.get()
            ).build(null)
    );


    public static Supplier<BlockEntityType<VisibleFluidTubeBlockEntity>> VISIBLE_FLUID_TUBE_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "visible_fluid_tube_block_entity",
            () -> BlockEntityType.Builder.of(
                    VisibleFluidTubeBlockEntity::new,
                    RegisterIndustryBlocks.PIPEWORKS_TUBE_BLOCK.get()
            ).build(null)
    );


    public static void register(IEventBus eventBus){
        BLOCK_ENTITIES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(SHUNT_DEPOT_BLOCK_ENTITY.get(), ShuntDepotBER::new);
        event.registerBlockEntityRenderer(SCARMETAL_SAW_BLOCK_ENTITY.get(), ScarmetalSawBER::new);
        event.registerBlockEntityRenderer(COAL_GENERATOR_BLOCK_ENTITY.get(), CoalPoweredHeatGeneratorBER::new);
        event.registerBlockEntityRenderer(VISIBLE_FLUID_TUBE_BLOCK_ENTITY.get(), VisibleFluidTubeBER::new);
        event.registerBlockEntityRenderer(MIXER_BLOCK_ENTITY.get(), MixerBER::new);
    }
}
