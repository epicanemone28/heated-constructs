package asof.heated_constructs;

import asof.heated_constructs.blocks.*;
import asof.heated_constructs.blocks.entities.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.blocks.entities.HeatNetworkReferenceBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class RegisterMisc {

    public static EnumProperty<HeatLevel> heatLevelProperty = EnumProperty.create("heat",HeatLevel.class);

    public static DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HeatedConstructs.MODID);
    public static DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(HeatedConstructs.MODID);
    public static DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HeatedConstructs.MODID);


    public static DeferredBlock<CoalPoweredHeatGeneratorBlock> COAL_GENERATOR = BLOCKS.registerBlock("coal_generator", CoalPoweredHeatGeneratorBlock::new);
    public static DeferredBlock<SimpleConductiveBlock> SCARMETAL_BLOCK = BLOCKS.registerBlock("scarmetal_block",SimpleConductiveBlock::new);
    public static DeferredBlock<SimpleConductivePillarBlock> SCARMETAL_HEAT_CABLE = BLOCKS.registerBlock("scarmetal_heat_cable",SimpleConductivePillarBlock::new);

    public static Supplier<BlockEntityType<HeatNetworkReferenceBlockEntity>> HEAT_NETWORK_REFERENCE = BLOCK_ENTITIES.register(
            "heat_network_reference",
            () -> BlockEntityType.Builder.of(
                    HeatNetworkReferenceBlockEntity::new,
                    SCARMETAL_BLOCK.get(), SCARMETAL_HEAT_CABLE.get()
            ).build(null)
    );

    public static Supplier<BlockEntityType<CoalPoweredHeatGeneratorBlockEntity>> COAL_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "coal_generator_block_entity",
            () -> BlockEntityType.Builder.of(
                    CoalPoweredHeatGeneratorBlockEntity::new,
                    COAL_GENERATOR.get()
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
}
