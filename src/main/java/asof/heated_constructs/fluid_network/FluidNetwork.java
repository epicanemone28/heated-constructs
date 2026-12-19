package asof.heated_constructs.fluid_network;

import asof.heated_constructs.fluid_network.graph.PipeNode;
import asof.heated_constructs.fluid_network.graph.PipeSpan;
import asof.heated_constructs.heat_network.HeatConductingBlock;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashSet;
import java.util.Set;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID)
public class FluidNetwork {
    Set<PipeNode> nodes = new HashSet<>();
    Set<PipeSpan> spans = new HashSet<>();


    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event) {
    }
}
