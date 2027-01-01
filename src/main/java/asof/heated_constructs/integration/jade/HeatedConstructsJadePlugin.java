package asof.heated_constructs.integration.jade;

import asof.heated_constructs.content.block.conductive.SimpleConductiveBlock;
import asof.heated_constructs.content.block.conductive.SimpleConductiveTubeBlock;
import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.content.machine.component.RecipeProcessor;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlock;
import asof.heated_constructs.content.machine.forge.BlastAlloyForgeBlock;
import asof.heated_constructs.content.machine.forge.BlastAlloyForgeBlockEntity;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlock;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.content.machine.mixer.MixerBlock;
import asof.heated_constructs.content.machine.mixer.MixerBlockEntity;
import asof.heated_constructs.content.machine.nuclear.heater.CheatHeaterBlock;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlock;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlockEntity;
import asof.heated_constructs.content.block.pipe.PipeJunctionBlock;
import asof.heated_constructs.network.fluid.FluidNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluids;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.ui.IElementHelper;
import snownee.jade.api.ui.BoxStyle;
import java.math.BigDecimal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/** Publishes machine status and cached pipe data without querying fluid tank capabilities. */
@WailaPlugin
public final class HeatedConstructsJadePlugin implements IWailaPlugin {

	private static final ResourceLocation STATUS =
			ResourceLocation.fromNamespaceAndPath(MOD_ID, "status");

	private static final ResourceLocation FLUID =
			ResourceLocation.fromNamespaceAndPath(MOD_ID, "fluid");

	private static final String STATUS_KEY = MOD_ID;
	private static final String FLUID_KEY = MOD_ID + "_fluids";

	private static final String SIZE_KEY = "size";
	private static final String PROGRESS_KEY = "progress";
	private static final String FUEL_KEY = "fuel";

	private static final String TRANSLATION_PREFIX =
			MOD_ID + ".jade.";


	@Override
	public void register(IWailaCommonRegistration registration) {
		registration.registerBlockDataProvider(
				MachineData.INSTANCE,
				AbstractHeatMachineBlockEntity.class
		);

		registration.registerBlockDataProvider(
				FluidData.INSTANCE, VisibleFluidTubeBlockEntity.class
		);
		registration.registerBlockDataProvider(
				FluidData.INSTANCE, PipeJunctionBlock.class
		);
	}

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		var status = StatusTooltip.INSTANCE;

		registration.registerBlockComponent(status, SimpleConductiveBlock.class);
		registration.registerBlockComponent(status, SimpleConductiveTubeBlock.class);
		registration.registerBlockComponent(status, BlastAlloyForgeBlock.class);
		registration.registerBlockComponent(status, CoalPoweredHeatGeneratorBlock.class);
		registration.registerBlockComponent(status, MixerBlock.class);
		registration.registerBlockComponent(status, ScarmetalSawBlock.class);
		registration.registerBlockComponent(status, ShuntDepotBlock.class);
		registration.registerBlockComponent(status, CheatHeaterBlock.class);

		registration.registerBlockComponent(
				FluidTooltip.INSTANCE, VisibleFluidTubeBlock.class
		);
		registration.registerBlockComponent(
				FluidTooltip.INSTANCE, PipeJunctionBlock.class
		);
	}

	private static Component translate(String key, Object... args) {
		return Component.translatable(TRANSLATION_PREFIX + key, args);
	}

	private enum MachineData implements IServerDataProvider<BlockAccessor> {
		INSTANCE;

		@Override
		public ResourceLocation getUid() {
			return STATUS;
		}

		@Override
		public void appendServerData(
				CompoundTag data,
				BlockAccessor accessor
		) {
			if (!(accessor.getBlockEntity()
					instanceof AbstractHeatMachineBlockEntity machine)) {
				return;
			}

			var status = new CompoundTag();

			if (machine.network != null) {
				status.putInt(SIZE_KEY, machine.network.getSize());
			}

			switch (machine) {
				case BlastAlloyForgeBlockEntity forge -> {
					if (forge.cookingTime > 0) {
						status.putInt(
								PROGRESS_KEY,
								Math.clamp(forge.cookingTime, 0, 100)
						);
					}
				}

				case MixerBlockEntity mixer ->
						appendProgress(status, mixer.recipeProcessor);

				case ScarmetalSawBlockEntity saw ->
						appendProgress(status, saw.recipeProcessor);

				case CoalPoweredHeatGeneratorBlockEntity generator -> {
					status.putInt(FUEL_KEY, generator.fuelLevel);
					appendProgress(status, generator.recipeProcessor);
				}

				default -> {
				}
			}

			if (!status.isEmpty()) {
				data.put(STATUS_KEY, status);
			}
		}

		private static void appendProgress(
				CompoundTag status,
				RecipeProcessor<?, ?> processor
		) {
			if (!processor.isProcessing()) {
				return;
			}

			int progress = (int) Math.clamp(
					processor.getProgress() * 100,
					0,
					100
			);

			status.putInt(PROGRESS_KEY, progress);
		}
	}

	private enum StatusTooltip implements IBlockComponentProvider {
		INSTANCE;

		@Override
		public ResourceLocation getUid() {
			return STATUS;
		}

		@Override
		public void appendTooltip(
				ITooltip tooltip,
				BlockAccessor accessor,
				IPluginConfig config
		) {
			var state = accessor.getBlockState();

			if (state.hasProperty(ModBlocks.HEAT_LEVEL)) {
				var heat = state.getValue(ModBlocks.HEAT_LEVEL);

				tooltip.add(translate(
						"heat",
						translate("heat." + heat.getSerializedName())
				));
			}

			if (state.getBlock() instanceof MixerBlock || state.getBlock() instanceof ShuntDepotBlock
					|| state.getBlock() instanceof ScarmetalSawBlock || state.getBlock() instanceof CoalPoweredHeatGeneratorBlock) {
				tooltip.add(Component.translatable(MOD_ID + ".machine.open").withStyle(net.minecraft.ChatFormatting.GRAY));
			}

			var data = accessor.getServerData();

			if (!data.contains(STATUS_KEY, Tag.TAG_COMPOUND)) {
				return;
			}

			var status = data.getCompound(STATUS_KEY);

			appendInteger(tooltip, status, SIZE_KEY, "network");
			appendInteger(tooltip, status, PROGRESS_KEY, "progress");
			appendInteger(tooltip, status, FUEL_KEY, "fuel");
		}

		private static void appendInteger(
				ITooltip tooltip,
				CompoundTag data,
				String key,
				String translation
		) {
			if (data.contains(key, Tag.TAG_INT)) {
				tooltip.add(translate(translation, data.getInt(key)));
			}
		}
	}

	private enum FluidData implements IServerDataProvider<BlockAccessor> {
		INSTANCE;

		@Override
		public ResourceLocation getUid() {
			return FLUID;
		}

		@Override
		public void appendServerData(
				CompoundTag data,
				BlockAccessor accessor
		) {
			var info = FluidNetwork.lookup(accessor.getLevel(), accessor.getPosition());
			if (info == null) return;
			var tag = new CompoundTag();
			tag.putInt(SIZE_KEY, info.size());
			if (info.mixed()) tag.putBoolean("mixed", true);
			if (info.fluid() != Fluids.EMPTY) {
				tag.putString("id", BuiltInRegistries.FLUID.getKey(info.fluid()).toString());
				tag.putDouble("supply", info.supply());
				if (!info.active()) tag.putBoolean("inactive", true);
				if (info.direction() != null) tag.putString("direction", info.direction().getName());
				if (Double.isFinite(info.local())) tag.putDouble("local", info.local());
			}
			data.put(FLUID_KEY, tag);
		}
	}

	private enum FluidTooltip implements IBlockComponentProvider {
		INSTANCE;

		@Override
		public ResourceLocation getUid() {
			return FLUID;
		}

		@Override
		public void appendTooltip(
				ITooltip tooltip,
				BlockAccessor accessor,
				IPluginConfig config
		) {
			var data = accessor.getServerData();

			if (!data.contains(FLUID_KEY)) return;
			var tag = data.getCompound(FLUID_KEY);
			if (tag.getBoolean("mixed")) {
				tooltip.add(translate("fluid.mixed"));
			} else if (!tag.contains("id")) {
				tooltip.add(translate("fluid.empty"));
			} else {
				var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString("id")));
				var helper = IElementHelper.get();
				double supply = tag.getDouble("supply");
				double local = tag.getDouble("local");
				boolean routed = local > 0 && !tag.getBoolean("inactive");
				var rate = BigDecimal.valueOf(routed ? local : supply).stripTrailingZeros().toPlainString();
				var label = translate(routed ? "fluid.rate" : "fluid.offered", rate, fluid.getFluidType().getDescription());
				var style = helper.progressStyle().overlay(helper.fluid(JadeFluidObject.of(fluid))).textColor(0xFFFFFFFF);
				// The texture fills the label. Its width does not represent storage or utilization.
				tooltip.add(helper.progress(1f, label, style, BoxStyle.getNestedBox(), false));
				if (routed && local != supply) tooltip.add(translate("fluid.supply", supply));
				if (tag.getBoolean("inactive")) tooltip.add(translate("fluid.inactive"));
				else if (tag.contains("local") && local == 0) tooltip.add(translate("fluid.still"));
				if (tag.contains("direction")) {
					tooltip.add(translate("fluid.flow", translate("fluid." + tag.getString("direction"))));
				}
			}
			tooltip.add(translate("fluid.size", tag.getInt(SIZE_KEY)));
		}
	}
}
