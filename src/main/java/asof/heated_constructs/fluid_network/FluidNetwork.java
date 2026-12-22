package asof.heated_constructs.fluid_network;

import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBlock;
import asof.heated_constructs.fluid_network.graph.PipeNode;
import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import asof.heated_constructs.fluid_network.graph.PipeNodeOutputDrain;
import asof.heated_constructs.fluid_network.graph.PipeSpan;
import asof.heated_constructs.helpers.Utils;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID)
public class FluidNetwork {
    Set<PipeNode> nodes = new HashSet<>();
    Set<PipeSpan> spans = new HashSet<>();
    public Fluid currentFluid = Fluids.EMPTY;


    public static PipeNodeEndpoint canPipe(LevelAccessor level, BlockPos pos, Direction face){
        if(!(level.getBlockState(pos).getBlock() instanceof FluidNetworkTarget target)) return new PipeNodeOutputDrain(pos,(Level) level);
        return target.getNode(face,pos,level);
    }

    public static PipeSpan parseSpanFromBlock(LevelAccessor level, BlockPos fromBlock, Direction dir){
        Block block = level.getBlockState(fromBlock).getBlock();
        Axis axis = dir.getAxis();
        boolean positive = Utils.isDirPositive(dir);

        PipeNodeEndpoint fromNode = null;

        if(block instanceof FluidNetworkTarget target){
            fromNode = target.getNode(dir,fromBlock,level);
        }

        int checkDist = 1;

        while(checkDist<999){
            BlockState state = level.getBlockState(fromBlock.relative(dir,checkDist));
            if(!(state.getBlock() instanceof VisibleFluidTubeBlock tubeBlock)) break;
            if(state.getValue(BlockStateProperties.AXIS) != axis) break;

            checkDist++;
        }

        BlockPos otherBlock = fromBlock.relative(dir,checkDist-1);

        PipeNodeEndpoint otherNode = canPipe(level, fromBlock, dir.getOpposite());

        PipeSpan span;
        if(positive){
            span = new PipeSpan(fromBlock.relative(dir),(Level) level,checkDist-1,axis);
            span.negative = fromNode;
            span.positive = otherNode;
            //span.flowDir = FlowDirection.POSITIVE;
        }else{
            span = new PipeSpan(fromBlock.relative(dir,checkDist-1),(Level) level,checkDist-1,axis);
            span.negative = otherNode;
            span.positive = fromNode;
            //span.flowDir = FlowDirection.NEGATIVE;
        }

        if(otherNode != null) otherNode.setConnection(span);
        if(fromNode != null) fromNode.setConnection(span);


        return span;
    }

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        if(!(event.getState().getBlock() instanceof FluidNetworkTarget target)) return;

        Logger logger = LogUtils.getLogger();

        for(Direction direction : Direction.values()){
            target.getNode(direction,event.getPos(), event.getLevel());
            PipeSpan span = parseSpanFromBlock(event.getLevel(),event.getPos(),direction);
            FluidNetwork network = new FluidNetwork();

            network.currentFluid = Fluids.LAVA;
            network.spans.add(span);

            span.network = network;

            span.syncFluidData();
        }
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event) {
    }


}
