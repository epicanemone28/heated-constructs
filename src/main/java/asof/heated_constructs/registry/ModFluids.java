package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.content.fluid.HotdogWaterFluidTypeExtensions;

import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID, value = Dist.CLIENT)
public class ModFluids {

    static DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, HeatedConstructs.MOD_ID);
    // The source fluid. This is usually named without specifying "source" in the name.
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOTDOG_WATER =
            FLUIDS.register(
                    // The registry name.
                    "hotdog_water",
                    // The source fluid supplier. Qualify the properties with the class name here.
                    () -> new BaseFlowingFluid.Source(ModFluids.HOTDOG_WATER_PROPERTIES));
    // The flowing fluid. The name is commonly prefixed with "flowing_".
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOTDOG_WATER =
            FLUIDS.register(
                    // The registry name.
                    "flowing_hotdog_water",
                    // The flowing fluid supplier. Again, qualify the properties with the class
                    // name.
                    () -> new BaseFlowingFluid.Flowing(ModFluids.HOTDOG_WATER_PROPERTIES));
    static DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, HeatedConstructs.MOD_ID);
    public static final DeferredHolder<FluidType, FluidType> HOTDOG_WATER_TYPE =
            FLUID_TYPES.register(
                    // The registry name of the fluid type. Usually it makes sense to name it the
                    // same as the `Fluid`.
                    "hotdog_water",
                    // The factory for the fluid type, accepting a `FluidType.Properties` object.
                    id ->
                            new FluidType(
                                    FluidType.Properties.create()
                                            .descriptionId(Util.makeDescriptionId("fluid", id))
                                            .sound(
                                                    SoundActions.BUCKET_FILL,
                                                    SoundEvents.BUCKET_FILL)
                                            .sound(
                                                    SoundActions.BUCKET_EMPTY,
                                                    SoundEvents.BUCKET_EMPTY)
                                            .canDrown(true)
                                            .canSwim(true)));
    // The fluid properties. We will use this later to connect additional stuff
    // to the fluid, for example the bucket.
    public static final BaseFlowingFluid.Properties HOTDOG_WATER_PROPERTIES =
            // Parameters are the fluid type, the source fluid and the flowing fluid.
            new BaseFlowingFluid.Properties(HOTDOG_WATER_TYPE, HOTDOG_WATER, FLOWING_HOTDOG_WATER);
    static DeferredRegister.Items BUCKET_ITEMS = DeferredRegister.createItems(HeatedConstructs.MOD_ID);
    public static final DeferredItem<BucketItem> HOTDOG_WATER_BUCKET =
            BUCKET_ITEMS.register(
                    "hotdog_water_bucket",
                    () -> new BucketItem(HOTDOG_WATER.get(), new Item.Properties()));

    public static void register(IEventBus eventBus) {
        FLUIDS.register(eventBus);
        FLUID_TYPES.register(eventBus);
        BUCKET_ITEMS.register(eventBus);
    }

    @SubscribeEvent
    public static void fluidTypeRegister(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new HotdogWaterFluidTypeExtensions(), HOTDOG_WATER_TYPE);
    }
}
