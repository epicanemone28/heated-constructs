package asof.heated_constructs.recipe.rending;

import asof.heated_constructs.registry.ModRecipes;
import com.mojang.logging.LogUtils;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/**
 * Derives one saw recipe per unambiguous log after the server has bound item tags.
 * The recipe manager owns the results and synchronizes them to both recipe viewers.
 * A new datapack load supplies a fresh manager without the previous derived recipes.
 */
@EventBusSubscriber(modid = MOD_ID)
public final class LogRendingRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final TagKey<Item> EXCLUDED_LOGS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "excluded_log_rending"));

    private LogRendingRecipes() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    private static void onServerStarted(ServerStartedEvent event) {
        addRecipes(event.getServer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        // A single player joining only needs the existing recipe sync.
        if (event.getPlayer() == null) {
            addRecipes(event.getPlayerList().getServer());
        }
    }

    private static void addRecipes(MinecraftServer server) {
        var manager = server.getRecipeManager();
        var explicitRecipes = manager.getAllRecipesFor(ModRecipes.RENDING_RECIPE_TYPE.get());
        Map<Item, ItemStack> planksByLog = new LinkedHashMap<>();
        for (var holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                collectPlanks(holder.value(), server, planksByLog);
            } catch (RuntimeException exception) {
                LOGGER.warn("Could not inspect crafting recipe {} for log rending", holder.id(), exception);
            }
        }

        List<RecipeHolder<?>> additions = new ArrayList<>();
        planksByLog.forEach((log, planks) -> {
            ItemStack input = log.getDefaultInstance();
            if (planks.isEmpty() || explicitRecipes.stream().anyMatch(holder ->
                    holder.value().getIngredient().ingredient().test(input))) {
                return;
            }

            ResourceLocation logName = BuiltInRegistries.ITEM.getKey(log);
            ResourceLocation recipeName = ResourceLocation.fromNamespaceAndPath(MOD_ID,
                    "rending/logs/" + logName.getNamespace() + "/" + logName.getPath());
            if (manager.byKey(recipeName).isPresent()) {
                return;
            }

            // Match the oak recipe's independent rolls, regardless of the crafting yield.
            var outputs = NonNullList.of(ChancedOutput.EMPTY,
                    new ChancedOutput(planks.copyWithCount(3), 1.0F),
                    new ChancedOutput(planks.copyWithCount(1), 0.5F),
                    new ChancedOutput(new ItemStack(Items.STICK), 0.25F));
            additions.add(new RecipeHolder<>(recipeName, new RendingRecipe(SizedIngredient.of(log, 1), outputs)));
        });

        if (!additions.isEmpty()) {
            var recipes = new ArrayList<>(manager.getOrderedRecipes());
            recipes.addAll(additions);
            manager.replaceRecipes(recipes);
        }
    }

    private static void collectPlanks(CraftingRecipe recipe, MinecraftServer server,
                                      Map<Item, ItemStack> planksByLog) {
        if (recipe.isSpecial() || !recipe.canCraftInDimensions(1, 1)) {
            return;
        }
        var ingredients = recipe.getIngredients();
        if (ingredients.size() != 1) {
            return;
        }
        Ingredient ingredient = ingredients.getFirst();
        for (ItemStack candidate : ingredient.getItems()) {
            if (!candidate.is(ItemTags.LOGS) || candidate.is(EXCLUDED_LOGS)) {
                continue;
            }
            ItemStack log = candidate.getItem().getDefaultInstance();
            CraftingInput input = CraftingInput.of(1, 1, List.of(log));
            if (!recipe.matches(input, server.overworld())) {
                continue;
            }
            ItemStack planks = recipe.assemble(input, server.registryAccess());
            if (planks.isEmpty() || !planks.is(ItemTags.PLANKS)) {
                continue;
            }
            // Different plank outputs for the same log require an explicit pack choice.
            planksByLog.merge(candidate.getItem(), planks, (first, next) ->
                    ItemStack.isSameItemSameComponents(first, next) ? first : ItemStack.EMPTY);
        }
    }
}
