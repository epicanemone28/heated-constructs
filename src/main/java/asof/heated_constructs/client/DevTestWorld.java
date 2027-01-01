package asof.heated_constructs.client;

import asof.heated_constructs.HeatedConstructs;

import com.mojang.logging.LogUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.validation.ContentValidationException;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

/**
 * Development title screen shortcut for a dedicated creative save. A pending marker
 * requests initial placement. Once ready, the save can be reopened without rebuilding.
 */
@EventBusSubscriber(modid = HeatedConstructs.MOD_ID, value = Dist.CLIENT)
public final class DevTestWorld {
    private static final String SAVE = "Heated Constructs Test";
    private static final String MARKER = ".heated-constructs-test";
    private static final String KEY = HeatedConstructs.MOD_ID + ".dev.world.";

    private DevTestWorld() {}

    @SubscribeEvent
    public static void addButton(ScreenEvent.Init.Post event) {
        if (FMLEnvironment.production || !(event.getScreen() instanceof TitleScreen title)) {
            return;
        }
        LevelStorageSource storage = Minecraft.getInstance().getLevelSource();
        boolean exists = storage.levelExists(SAVE);
        Tooltip normal = Tooltip.create(Component.translatable(KEY + (exists ? "load" : "create")));
        Tooltip reset = Tooltip.create(Component.translatable(KEY + "reset"));
        event.addListener(
                new Button(
                        Button.builder(
                                        Component.translatable(KEY + "button"),
                                        button -> open(title, Screen.hasShiftDown()))
                                .bounds(6, 6, 92, 20)
                                .tooltip(normal)) {
                    @Override
                    protected void renderWidget(
                            GuiGraphics graphics,
                            int mouseX,
                            int mouseY,
                            float partialTick
                    ) {
                        Tooltip tooltip = exists && Screen.hasShiftDown() ? reset : normal;
                        if (getTooltip() != tooltip) {
                            setTooltip(tooltip);
                        }
                        super.renderWidget(graphics, mouseX, mouseY, partialTick);
                    }
                });
    }

    private static void open(
            TitleScreen title,
            boolean reset
    ) {
        Minecraft client = Minecraft.getInstance();
        LevelStorageSource storage = client.getLevelSource();
        Path folder = storage.getLevelPath(SAVE);
        WorldOpenFlows flows = client.createWorldOpenFlows();
        try {
            if (storage.levelExists(SAVE)) {
                if (!reset) {
                    flows.openWorld(SAVE, () -> client.setScreen(title));
                    return;
                }
                if (Files.isSymbolicLink(folder)
                        || !Files.isRegularFile(
                                folder.resolve(MARKER), LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Refusing to replace an unmarked or linked save");
                }
                // Only reset the marked development save after acquiring its session lock.
                try (LevelStorageSource.LevelStorageAccess access =
                        storage.validateAndCreateAccess(SAVE)) {
                    access.deleteLevel();
                }
            }
            Files.createDirectories(storage.getBaseDir());
            Files.createDirectory(folder);
            Files.writeString(folder.resolve(MARKER), "pending");
        } catch (IOException | ContentValidationException error) {
            LogUtils.getLogger().error("Cannot prepare test world", error);
            SystemToast.onWorldAccessFailure(client, SAVE);
            return;
        }

        var rules = new GameRules();
        rules.getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS).set(0, null);
        rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        var settings =
                new LevelSettings(
                        SAVE,
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        true,
                        rules,
                        WorldDataConfiguration.DEFAULT);
        flows.createFreshLevel(
                SAVE,
                settings,
                new WorldOptions(12345L, false, false),
                registry ->
                        registry.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions(),
                title);
    }

    /** Builds the marked overworld on the integrated server before the first player joins. */
    @SubscribeEvent
    public static void populate(ServerStartedEvent event) {
        if (FMLEnvironment.production || event.getServer().isDedicatedServer()) {
            return;
        }
        Path root = event.getServer().getWorldPath(LevelResource.ROOT).normalize();
        Path marker = root.resolve(MARKER);
        if (!root.endsWith(SAVE)
                || Files.isSymbolicLink(root)
                || !Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        try {
            if (!Files.readString(marker).equals("pending")) {
                return;
            }
            TestWorldLayout.build(event.getServer().overworld());
            Files.writeString(marker, "awaiting-first-spawn");
            LogUtils.getLogger().info("Built Heated Constructs test world");
        } catch (IOException error) {
            LogUtils.getLogger().error("Cannot update test world marker", error);
        }
    }

    @SubscribeEvent
    public static void faceStations(PlayerEvent.PlayerLoggedInEvent event) {
        if (FMLEnvironment.production || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.serverLevel().getServer();
        if (server.isDedicatedServer() || player.serverLevel() != server.overworld()) {
            return;
        }
        Path root = server.getWorldPath(LevelResource.ROOT).normalize();
        Path marker = root.resolve(MARKER);
        if (!root.endsWith(SAVE)
                || Files.isSymbolicLink(root)
                || !Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }

        try {
            if (!Files.readString(marker).equals("awaiting-first-spawn")) {
                return;
            }
            ServerLevel level = server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            player.connection.teleport(
                    spawn.getX() + 0.5,
                    spawn.getY(),
                    spawn.getZ() + 0.5,
                    level.getSharedSpawnAngle(),
                    7.0f);
            Files.writeString(marker, "ready");
        } catch (IOException error) {
            LogUtils.getLogger().error("Cannot initialize test world spawn", error);
        }
    }
}
