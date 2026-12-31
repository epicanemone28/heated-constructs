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
import net.minecraft.nbt.CompoundTag;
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

import java.util.List;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

@WailaPlugin
public final class HeatedConstructsJadePlugin implements IWailaPlugin {
    private static final ResourceLocation STATUS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "status");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(new MachineData(), AbstractHeatMachineBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        var tooltip = new StatusTooltip();
        for (var block : List.of(SimpleConductiveBlock.class, SimpleConductiveTubeBlock.class,
                BlastAlloyForgeBlock.class, CoalPoweredHeatGeneratorBlock.class, MixerBlock.class,
                ScarmetalSawBlock.class, ShuntDepotBlock.class, CheatHeaterBlock.class)) {
            registration.registerBlockComponent(tooltip, block);
        }
    }

    private static final class MachineData implements IServerDataProvider<BlockAccessor> {
        @Override public ResourceLocation getUid() { return STATUS; }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof AbstractHeatMachineBlockEntity machine)) {
                return;
            }
            var status = new CompoundTag();
            if (machine.network != null) {
                status.putInt("size", machine.network.getSize());
            }
            if (machine instanceof BlastAlloyForgeBlockEntity forge && forge.cookingTime > 0) {
                status.putInt("progress", Math.min(100, forge.cookingTime));
            } else if (machine instanceof MixerBlockEntity mixer) {
                progress(status, mixer.recipeProcessor);
            } else if (machine instanceof ScarmetalSawBlockEntity saw) {
                progress(status, saw.recipeProcessor);
            } else if (machine instanceof CoalPoweredHeatGeneratorBlockEntity generator) {
                status.putInt("fuel", generator.fuelLevel);
                progress(status, generator.recipeProcessor);
            }
            data.put(MOD_ID, status);
        }

        private void progress(CompoundTag status, RecipeProcessor<?, ?> processor) {
            if (processor.isProcessing()) {
                status.putInt("progress", (int) Math.clamp(processor.getProgress() * 100, 0, 100));
            }
        }
    }

    private static final class StatusTooltip implements IBlockComponentProvider {
        @Override public ResourceLocation getUid() { return STATUS; }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var state = accessor.getBlockState();
            if (state.hasProperty(ModBlocks.HEAT_LEVEL)) {
                String heat = state.getValue(ModBlocks.HEAT_LEVEL).getSerializedName();
                tooltip.add(Component.translatable("heated_constructs.jade.heat",
                        Component.translatable("heated_constructs.jade.heat." + heat)));
            }
            var status = accessor.getServerData().getCompound(MOD_ID);
            if (status.contains("size")) {
                tooltip.add(Component.translatable("heated_constructs.jade.network", status.getInt("size")));
            }
            if (status.contains("progress")) {
                tooltip.add(Component.translatable("heated_constructs.jade.progress", status.getInt("progress")));
            }
            if (status.contains("fuel")) {
                tooltip.add(Component.translatable("heated_constructs.jade.fuel", status.getInt("fuel")));
            }
        }
    }
}
