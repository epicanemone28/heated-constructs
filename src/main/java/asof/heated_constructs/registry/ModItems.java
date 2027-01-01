package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HeatedConstructs.MOD_ID);

    // Materials

    public static final DeferredItem<Item> SCARMETAL_BLOOM_ITEM = register("scarmetal_bloom");

    public static final DeferredItem<Item> FUEL = register("fuel");

    // Food

    public static final DeferredItem<Item> RAW_HOTDOG =
            registerFood(
                    "raw_hotdog",
                    new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationModifier(0.4F)
                            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 180), 0.5F)
                            .build());

    public static final DeferredItem<Item> BURNT_HOTDOG =
            registerFood(
                    "burnt_hotdog",
                    new FoodProperties.Builder()
                            .nutrition(1)
                            .saturationModifier(0.1F)
                            .effect(() -> new MobEffectInstance(MobEffects.WITHER, 80), 1.0F)
                            .build());

    public static final DeferredItem<Item> BOILED_HOTDOG = registerFood("boiled_hotdog", 8, 0.6F);

    public static final DeferredItem<Item> CUT_LOAF = registerFood("cut_loaf", 5, 0.6F);

    public static final DeferredItem<Item> PASSABLE_HOTDOG = registerFood("passable_hotdog", 16, 0.8F);

    private ModItems() {}

    private static DeferredItem<Item> register(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    private static DeferredItem<Item> register(
            String name,
            Item.Properties properties
    ) {
        return ITEMS.registerSimpleItem(name, properties);
    }

    private static DeferredItem<Item> registerFood(
            String name,
            FoodProperties properties
    ) {
        return register(name, new Item.Properties().food(properties));
    }

    private static DeferredItem<Item> registerFood(
            String name,
            int nutrition,
            float saturation
    ) {
        return registerFood(
                name,
                new FoodProperties.Builder()
                        .nutrition(nutrition)
                        .saturationModifier(saturation)
                        .build());
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
