package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.content.block.ConveyorBeltBlockEntity;
import asof.heated_constructs.content.block.ConveyorBeltRenderer;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlockEntity;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeRenderer;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlockEntity;
import asof.heated_constructs.content.machine.depot.ShuntDepotRenderer;
import asof.heated_constructs.content.machine.forge.BlastAlloyForgeBlockEntity;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorRenderer;
import asof.heated_constructs.content.machine.mixer.MixerBlockEntity;
import asof.heated_constructs.content.machine.mixer.MixerRenderer;
import asof.heated_constructs.content.machine.nuclear.heater.CheatHeaterBlockEntity;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.content.machine.saw.ScarmetalSawRenderer;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public class ModBlockEntities {

    public static DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HeatedConstructs.MOD_ID);

    public static Supplier<BlockEntityType<CoalPoweredHeatGeneratorBlockEntity>>
            COAL_GENERATOR_BLOCK_ENTITY =
                    BLOCK_ENTITIES.register(
                            "coal_generator_block_entity",
                            () ->
                                    BlockEntityType.Builder.of(
                                                    CoalPoweredHeatGeneratorBlockEntity::new,
                                                    ModBlocks.COAL_GENERATOR.get())
                                            .build(null));

    public static Supplier<BlockEntityType<CheatHeaterBlockEntity>> CHEAT_HEATER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "cheat_heater_block_entity",
                    () ->
                            BlockEntityType.Builder.of(
                                            CheatHeaterBlockEntity::new,
                                            ModBlocks.CHEAT_HEATER.get())
                                    .build(null));

    public static Supplier<BlockEntityType<BlastAlloyForgeBlockEntity>>
            BLAST_ALLOY_FORGE_BLOCK_ENTITY =
                    BLOCK_ENTITIES.register(
                            "blast_alloy_forge_block_entity",
                            () ->
                                    BlockEntityType.Builder.of(
                                                    BlastAlloyForgeBlockEntity::new,
                                                    ModBlocks.BLAST_ALLOY_FORGE.get())
                                            .build(null));

    public static Supplier<BlockEntityType<ScarmetalSawBlockEntity>> SCARMETAL_SAW_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "scarmetal_saw_block_entity",
                    () ->
                            BlockEntityType.Builder.of(
                                            ScarmetalSawBlockEntity::new,
                                            ModBlocks.SCARMETAL_SAW.get())
                                    .build(null));

    public static Supplier<BlockEntityType<MixerBlockEntity>> MIXER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "mixer_block_entity",
                    () ->
                            BlockEntityType.Builder.of(MixerBlockEntity::new, ModBlocks.MIXER.get())
                                    .build(null));

    public static Supplier<BlockEntityType<ShuntDepotBlockEntity>> SHUNT_DEPOT_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "shunt_depot_block_entity",
                    () ->
                            BlockEntityType.Builder.of(
                                            ShuntDepotBlockEntity::new, ModBlocks.SHUNT_DEPOT.get())
                                    .build(null));

    public static Supplier<BlockEntityType<VisibleFluidTubeBlockEntity>>
            VISIBLE_FLUID_TUBE_BLOCK_ENTITY =
                    BLOCK_ENTITIES.register(
                            "visible_fluid_tube_block_entity",
                            () ->
                                    BlockEntityType.Builder.of(
                                                    VisibleFluidTubeBlockEntity::new,
                                                    ModBlocks.PIPEWORKS_TUBE_BLOCK.get())
                                            .build(null));

    public static final Supplier<BlockEntityType<ConveyorBeltBlockEntity>> BELT =
            BLOCK_ENTITIES.register(
                    "conveyor_belt",
                    () ->
                            BlockEntityType.Builder.of(
                                            ConveyorBeltBlockEntity::new,
                                            ModBlocks.CONVEYOR_BELT.get())
                                    .build(null));

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BELT.get(), (belt, side) -> belt.inventory);
    }

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BELT.get(), ConveyorBeltRenderer::new);
        event.registerBlockEntityRenderer(SHUNT_DEPOT_BLOCK_ENTITY.get(), ShuntDepotRenderer::new);
        event.registerBlockEntityRenderer(SCARMETAL_SAW_BLOCK_ENTITY.get(), ScarmetalSawRenderer::new);
        event.registerBlockEntityRenderer(COAL_GENERATOR_BLOCK_ENTITY.get(), CoalPoweredHeatGeneratorRenderer::new);
        event.registerBlockEntityRenderer(VISIBLE_FLUID_TUBE_BLOCK_ENTITY.get(), VisibleFluidTubeRenderer::new);
        event.registerBlockEntityRenderer(MIXER_BLOCK_ENTITY.get(), MixerRenderer::new);
    }
}
