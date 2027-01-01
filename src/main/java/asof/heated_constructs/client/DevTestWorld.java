package asof.heated_constructs.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.validation.ContentValidationException;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/**
 * Development title screen shortcut for a dedicated creative save. A pending marker
 * requests initial placement. Once ready, the save can be reopened without rebuilding.
 */
@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class DevTestWorld {
	private static final String SAVE = "Heated Constructs Test";
	private static final String MARKER = ".heated-constructs-test";
	private static final String KEY = MOD_ID + ".dev.world.";

	private DevTestWorld() {}

	@SubscribeEvent
	public static void addButton(ScreenEvent.Init.Post event) {
		if (FMLEnvironment.production || !(event.getScreen() instanceof TitleScreen title)) return;
		var storage = Minecraft.getInstance().getLevelSource();
		boolean exists = storage.levelExists(SAVE);
		var normal = Tooltip.create(Component.translatable(KEY + (exists ? "load" : "create")));
		var reset = Tooltip.create(Component.translatable(KEY + "reset"));
		event.addListener(new Button(Button.builder(Component.translatable(KEY + "button"),
				button -> open(title, Screen.hasShiftDown())).bounds(6, 6, 92, 20).tooltip(normal)) {
			@Override
			protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
				var tooltip = exists && Screen.hasShiftDown() ? reset : normal;
				if (getTooltip() != tooltip) setTooltip(tooltip);
				super.renderWidget(graphics, mouseX, mouseY, partialTick);
			}
		});
	}

	private static void open(TitleScreen title, boolean reset) {
		var client = Minecraft.getInstance();
		var storage = client.getLevelSource();
		var folder = storage.getLevelPath(SAVE);
		var flows = client.createWorldOpenFlows();
		try {
			if (storage.levelExists(SAVE)) {
				if (!reset) {
					flows.openWorld(SAVE, () -> client.setScreen(title));
					return;
				}
				if (Files.isSymbolicLink(folder) || !Files.isRegularFile(folder.resolve(MARKER), LinkOption.NOFOLLOW_LINKS)) {
					throw new IOException("Refusing to replace an unmarked or linked save");
				}
				// Check the session lock before moving the whole save, including mod data.
				try (var access = storage.validateAndCreateAccess(SAVE)) {
					Files.createDirectories(storage.getBackupPath());
				}
				Files.move(folder, storage.getBackupPath().resolve(SAVE + "-" + System.currentTimeMillis()));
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
		rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, null);
		rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
		rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
		rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
		var settings = new LevelSettings(SAVE, GameType.CREATIVE, false, Difficulty.PEACEFUL,
				true, rules, WorldDataConfiguration.DEFAULT);
		flows.createFreshLevel(SAVE, settings, new WorldOptions(12345L, false, false),
				registry -> registry.registryOrThrow(Registries.WORLD_PRESET)
						.getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
	}

	/** Builds the marked overworld on the integrated server before the first player joins. */
	@SubscribeEvent
	public static void populate(ServerStartedEvent event) {
		if (FMLEnvironment.production || event.getServer().isDedicatedServer()) return;
		var root = event.getServer().getWorldPath(LevelResource.ROOT).normalize();
		var marker = root.resolve(MARKER);
		if (!root.endsWith(SAVE) || Files.isSymbolicLink(root)
				|| !Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) return;
		try {
			if (!Files.readString(marker).equals("pending")) return;
			TestWorldLayout.build(event.getServer().overworld());
			Files.writeString(marker, "ready");
			LogUtils.getLogger().info("Built Heated Constructs test world");
		} catch (IOException error) {
			LogUtils.getLogger().error("Cannot update test world marker", error);
		}
	}
}
