package asof.heated_constructs.fluid_network;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.blocks.OmniPipeBlock;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBlock;
import asof.heated_constructs.fluid_network.graph.*;
import asof.heated_constructs.helpers.LevelBlockFace;
import asof.heated_constructs.helpers.Utils;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.*;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID)
public class FluidNetwork {
    Set<PipeNode> nodes = new HashSet<>();
    Set<PipeSpan> spans = new HashSet<>();
    public Fluid currentFluid = Fluids.EMPTY;

    private static class PendingFace {
        public LevelBlockFace face;
        public PipeNode node;

        public PendingFace(LevelBlockFace face, PipeNode node) {
            this.face = face;
            this.node = node;
        }
    }

    private void updateAllSpans() {
        for (PipeSpan span : this.spans) {
            span.syncFluidData();
        }
    }

    public HashSet<BlockPos> checkedPositions = new HashSet<>();
    // a temporary list of block faces that are yet to be checked for a pipe/component
    private List<PendingFace> pendingFaces = new ArrayList<>();
    private HashSet<LevelBlockFace> seenFaces = new HashSet<>();

    // suboptimal, but breaks cycles..
    private void markAsPending(LevelBlockFace face, PipeNode sourceNode){
        if(seenFaces.contains(face)) return;

        pendingFaces.add(new PendingFace(face,sourceNode));
        seenFaces.add(face);
    }

    public PipeNodeBlob blobNode(Level level, BlockPos startPos, @Nullable LevelBlockFace enteredFace){
        List<BlockPos> toCheck = new ArrayList<>();
        toCheck.add(startPos);

        PipeNodeBlob node = new PipeNodeBlob();
        this.nodes.add(node);

        while(!toCheck.isEmpty()){
            BlockPos pos = toCheck.removeFirst();
            checkedPositions.add(pos);

            for (Direction dir : Direction.values()) {
                BlockPos relPos = pos.relative(dir);
                if(checkedPositions.contains(relPos)) continue;

                if(level.getBlockState(relPos).getBlock() instanceof OmniPipeBlock){
                    toCheck.add(relPos);
                }else{
                    LevelBlockFace face = new LevelBlockFace(level,pos,dir);
                    if(!face.equals(enteredFace)) markAsPending(face,node);
                }
            }
        }

        return node;
    }

    public void clearData(){
        this.nodes.clear();
        this.spans.clear();
        this.checkedPositions.clear();
        this.pendingFaces.clear();
        this.seenFaces.clear();

        this.currentFluid = Fluids.EMPTY;
    }

    public void initFromProducer(LevelBlockFace originNodeLocation){
        clearData();

        PipeNode node = parseConnection(originNodeLocation);
        this.nodes.add(node);

        markAsPending(originNodeLocation,node);

        processNetwork();
    }

    public void initFromBlob(Level level, BlockPos blobOrigin){
        clearData();

        PipeNode node = blobNode(level,blobOrigin,null);
        this.nodes.add(node);

        processNetwork();
    }

    public void initFromPipe(Level level, BlockPos pos){
        BlockState state = level.getBlockState(pos);
        if(!(state.getBlock() instanceof VisibleFluidTubeBlock fluidTubeBlock)) return;
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Direction negative = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        int i = 0;
        while(i<999 && level.getBlockState(pos.relative(negative,i)).getBlock() instanceof VisibleFluidTubeBlock) i++;

        LevelBlockFace face = new LevelBlockFace(level,pos.relative(negative,i),positive);
        PipeNode node = parseConnection(face);
        markAsPending(face,node);
        processNetwork();
    }

    // enumerates the current list of pending faces, looking at spans of blocks and updating nodes accordingly.
    public void processNetwork(){
        Logger logger = LogUtils.getLogger();
        int i = 0;
        while(i<pendingFaces.size()){

            logger.info("processing {}",i);

            PendingFace face = this.pendingFaces.get(i);
            PipeSpan span = parseSpanFromBlock(face.face,face.node);
            span.network = this;
            this.nodes.add(span.negative);
            this.nodes.add(span.positive);

            this.spans.add(span);

            i++;
        }

        this.currentFluid = Fluids.EMPTY;

        for (PipeNode pipeNode : this.nodes) {
            if(pipeNode instanceof PipeNodeInput input){
                this.currentFluid = input.fluid;
            }
        }

        updateAllSpans();
    }

    public PipeNode parseConnection(LevelBlockFace face){

        if((face.getBlockState().getBlock() instanceof OmniPipeBlock)){
            blobNode(face.getLevel(),face.getRelative().getPos(), face.getOpposite());
        }

        if((face.getBlockState().getBlock() instanceof FluidNetworkTarget target)){
            return target.getNode(face);
        }

        return new PipeNodeOutputDrain(face.getPos(), face.getLevel());
    }

    public PipeSpan parseSpanFromBlock(LevelBlockFace face) {
        if(face.getBlockState().getBlock() instanceof FluidNetworkTarget target){
            return parseSpanFromBlock(face,target.getNode(face));
        }else{
            return parseSpanFromBlock(face,null);
        }
    }

    public PipeSpan parseSpanFromBlock(LevelBlockFace face, PipeNode fromNode){
        Block block = face.getBlockState().getBlock();

        Axis axis = face.getFace().getAxis();
        boolean positive = Utils.isDirPositive(face.getFace());



        int checkDist = 1;

        while(checkDist<999){
            BlockState state = face.getRelative(checkDist).getBlockState();
            if(!(state.getBlock() instanceof VisibleFluidTubeBlock tubeBlock)) break;
            if(state.getValue(BlockStateProperties.AXIS) != axis) break;

            checkDist++;
        }

        PipeNode otherNode = parseConnection(face.getOpposite(checkDist-1));

        PipeSpan span;
        if(positive){
            span = new PipeSpan(face.getRelative().getPos(), face.getLevel(), checkDist-1, axis);
            span.negative = fromNode;
            span.positive = otherNode;
        }else{
            span = new PipeSpan(face.getRelative(checkDist-1).getPos(),  face.getLevel(), checkDist-1, axis);
            span.negative = otherNode;
            span.positive = fromNode;
        }

        if(otherNode != null) otherNode.joinSpan(span);
        if(fromNode != null) fromNode.joinSpan(span);

        return span;
    }

    public static void NetworkStatusMaybeChanged(Level level, BlockPos pos){
        BlockState state = level.getBlockState(pos);

        Block block = state.getBlock();
        if(block instanceof FluidNetworkTarget target){
            for(Direction direction : Direction.values()) {
                FluidNetwork network = new FluidNetwork();
                network.initFromProducer(new LevelBlockFace(level, pos, direction));
                network.updateAllSpans();
            }
        } else if (block instanceof OmniPipeBlock omniPipeBlock) {
            FluidNetwork network = new FluidNetwork();
            network.initFromBlob(level, pos);
            network.updateAllSpans();
        } else if (block instanceof VisibleFluidTubeBlock visibleFluidTubeBlock) {
            FluidNetwork network = new FluidNetwork();
            network.initFromPipe(level, pos);
            network.updateAllSpans();
        }
    }

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        NetworkStatusMaybeChanged((Level) event.getLevel(), event.getPos());
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event) {

        for(Direction direction : Direction.values()) {
            NetworkStatusMaybeChanged((Level) event.getLevel(), event.getPos().relative(direction));
        }
    }


}
