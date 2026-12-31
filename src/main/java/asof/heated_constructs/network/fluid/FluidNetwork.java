package asof.heated_constructs.network.fluid;

import asof.heated_constructs.network.fluid.connection.FluidNetworkTarget;
import asof.heated_constructs.network.fluid.graph.PipeNode;
import asof.heated_constructs.network.fluid.graph.PipeNodeLabel;
import asof.heated_constructs.network.fluid.graph.PipeSpan;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeBlob;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeDeadEnd;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeEndpoint;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeInput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutputDrain;
import asof.heated_constructs.config.HeatedConstructsConfig;
import asof.heated_constructs.content.block.pipe.OmniPipeBlock;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import asof.heated_constructs.util.LevelBlockFace;
import asof.heated_constructs.util.Utils;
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
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.*;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public class FluidNetwork {
    Set<PipeNode> nodes = new HashSet<>();
    Set<PipeSpan> spans = new HashSet<>();
    public Fluid currentFluid;

    public void inputChanged(PipeNodeInput pipeNodeInput) {
        recomputeFluid();
    }

    private void recomputeFluid(){
        Fluid oldFluid = this.currentFluid;

        this.currentFluid = Fluids.EMPTY;

        for (PipeNode pipeNode : this.nodes) {
            if(pipeNode instanceof PipeNodeInput input){
                if(currentFluid != Fluids.EMPTY && currentFluid != input.fluid){
                    // TODO: needs a better "error liquid" i guess. that or to do something more destructive
                    this.currentFluid = Fluids.WATER;
                    break;
                }
                this.currentFluid = input.fluid;
            }
        }

        for (PipeNode pipeNode : this.nodes) {
            if(pipeNode instanceof PipeNodeOutput output) {
                output.fluidChanged(currentFluid);
            }
        }
        calculateFlowInfo();
        updateAllSpans();
    }

    private static class PendingFace {
        public LevelBlockFace face;
        public PipeNode node;
        public boolean visited = false;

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

    public HashMap<BlockPos,PipeNodeBlob> blobNodePosMap = new HashMap<>();
    // a temporary list of block faces that are yet to be checked for a pipe/component
    private final List<PendingFace> pendingFaces = new ArrayList<>();
    private final HashSet<LevelBlockFace> seenFaces = new HashSet<>();

    // suboptimal, but breaks cycles..
    private void markAsPending(LevelBlockFace face, PipeNode sourceNode){
        if(seenFaces.contains(face)) {
            return;
        }

        pendingFaces.add(new PendingFace(face,sourceNode));
        seenFaces.add(face);
    }

    public PipeNodeBlob blobNode(Level level, BlockPos startPos, @Nullable LevelBlockFace enteredFace){

        // handles loops without introducing extra redundant blob nodes that break things
        if(blobNodePosMap.containsKey(startPos)) {
            return blobNodePosMap.get(startPos);
        }

        List<BlockPos> toCheck = new ArrayList<>();
        toCheck.add(startPos);


        Logger logger = LogUtils.getLogger();
        if(HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("processing blob from {}",startPos);
        }
        int checkedPositionCount = 0;

        PipeNodeBlob node = new PipeNodeBlob();
        this.nodes.add(node);

        while(!toCheck.isEmpty()){
            checkedPositionCount++;
            BlockPos pos = toCheck.removeFirst();
            blobNodePosMap.put(pos,node);

            for (Direction dir : Direction.values()) {
                BlockPos relPos = pos.relative(dir);
                if(blobNodePosMap.containsKey(relPos)) {
                    continue;
                }

                if(level.getBlockState(relPos).getBlock() instanceof OmniPipeBlock){
                    if(HeatedConstructsConfig.excessiveDebugLogging) {
                        logger.info("added {}",relPos);
                    }
                    toCheck.add(relPos);
                }else{
                    LevelBlockFace face = new LevelBlockFace(level,pos,dir);
                    if(!face.equals(enteredFace)) {
                        markAsPending(face,node);
                    }
                }
            }
        }


        if(HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("checked {} blocks",checkedPositionCount);
        }

        return node;
    }

    public void clearData(){
        this.nodes.clear();
        this.spans.clear();
        this.blobNodePosMap.clear();
        this.pendingFaces.clear();
        this.seenFaces.clear();

        this.currentFluid = Fluids.EMPTY;
    }

    public void initFromProducer(LevelBlockFace originNodeLocation){
        clearData();

        PipeNode node = parseConnection(originNodeLocation,0);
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
        Logger logger = LogUtils.getLogger();

        BlockState state = level.getBlockState(pos);
        if(!(state.getBlock() instanceof VisibleFluidTubeBlock fluidTubeBlock)) {
            return;
        }
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Direction negative = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);

        int i = 0;
        while(i<999 && level.getBlockState(pos.relative(negative,i+1)).getBlock() instanceof VisibleFluidTubeBlock) i++;

        LevelBlockFace face = new LevelBlockFace(level,pos.relative(negative,i+1),positive);

        int i2 = 0;
        while(i2<999 && face.getOpposite(i2).getBlockState().getBlock() instanceof VisibleFluidTubeBlock) i2++;

        PipeNode node = parseConnection(face,i2);
        if(HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("initializing pipe with negative node position @{} facing {} and length {}",face.getPos(),face.getFace(),i2);
        }
        markAsPending(face,node);
        processNetwork();
    }

    // enumerates the current list of pending faces, looking at spans of blocks and updating nodes accordingly.
    public void processNetwork(){
        Logger logger = LogUtils.getLogger();
        if(HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("");
        }
        if(HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("started processing network");
        }
        int i = 0;
        while(i<pendingFaces.size()){

            if(i%2500 == 2499) {
                logger.info("processing is taking waaay too long.. something's up!! {}",i);
            }
            if(i>100000){
                logger.info("network computation was aborted.. #prochoice");
                break;
            }

            PendingFace face = this.pendingFaces.get(i);
            if(face.visited){
                i++;
                continue;
            }
            face.visited = true;

            PipeSpan span = parseSpanFromBlock(face.face,face.node);
            if(span.pipeCount == 0 && span.getOther(face.node) instanceof PipeNodeDeadEnd){
                face.node.leaveSpan(span);
                i++;
                continue;
            }


            if(HeatedConstructsConfig.excessiveDebugLogging) {
                logger.info("pipe span at position {} in direction +{}, {}b",span.start,span.axis.getName(),span.pipeCount);
            }
            for(PipeNode node : new PipeNode[]{span.negative,span.positive}){
                String classname = Arrays.stream(node.getClass().getName().split("\\.")).toList().getLast();
                if(node instanceof PipeNodeEndpoint endpoint){
                    if(HeatedConstructsConfig.excessiveDebugLogging) {
                        logger.info("- node @{} {}#{}",endpoint.actorPosition, classname,node.hashCode());
                    }
                }else{
                    if(HeatedConstructsConfig.excessiveDebugLogging) {
                        logger.info("- node {}#{}",classname,node.hashCode());
                    }
                }
            }

            span.network = this;

            this.nodes.add(span.negative);
            this.nodes.add(span.positive);
            this.spans.add(span);

            i++;
        }

        recomputeFluid();
    }

    public void calculateFlowInfo(){

        boolean hasInputs = false;
        boolean hasOutputs = false;
        for (PipeNode node : nodes) {
            if(node instanceof PipeNodeInput) {
                hasInputs = true;
            }
            if(node instanceof PipeNodeOutput) {
                hasOutputs = true;
            }
        }

        for (PipeNode node : nodes) {
            node.clearLabel();
            if(node instanceof PipeNodeInput && hasOutputs) {
                node.setLabel(PipeNodeLabel.INPUT);
            }
            if(node instanceof PipeNodeOutput && hasInputs) {
                node.setLabel(PipeNodeLabel.OUTPUT);
            }
            if(node instanceof PipeNodeDeadEnd) {
                node.setLabel(PipeNodeLabel.DEAD_END);
            }
            // blob with only 1 connection are by definition dead ends..
            if(node instanceof PipeNodeBlob blob && blob.connections.size() == 1) {
                node.setLabel(PipeNodeLabel.DEAD_END);
            }
        }


        boolean anythingChanged = true;
        while(anythingChanged){
            anythingChanged = false;

            for (PipeSpan span : spans) {
                switch (span.flowDir){
                    case POSITIVE, NEGATIVE -> {}
                    default -> span.flowDir = PipeNodeLabel.compare(span.positive.getLabel(),span.negative.getLabel());
                }

            }

            for (PipeNode node : nodes) {
                if(node instanceof PipeNodeBlob blobNode){
                    PipeNodeLabel sumLabel = null;

                    HashMap<PipeSpan,PipeNodeLabel> labelHashMap = new HashMap<>();
                    for (PipeSpan span : blobNode.connections) {
                        PipeNodeLabel otherLabel = span.getOther(node).getLabel();
                        labelHashMap.put(span,otherLabel);

                        switch(sumLabel){
                            case null -> {
                                if(otherLabel != PipeNodeLabel.UNCLEAR) {
                                    sumLabel = otherLabel;
                                }
                            }
                            case DEAD_END -> {
                                if(otherLabel != PipeNodeLabel.UNCLEAR && otherLabel != null) {
                                    sumLabel = otherLabel;
                                }
                            }
                            case INPUT, OUTPUT -> {
                                if(otherLabel == null || otherLabel == PipeNodeLabel.DEAD_END){
                                }else{
                                    if(otherLabel != sumLabel) {
                                        sumLabel = PipeNodeLabel.UNCLEAR;
                                    }
                                }
                            }
                            case UNCLEAR -> {
                            }
                        }
                    }

                    int undecided = labelHashMap.values().stream().filter(Objects::isNull).toArray().length;

                    if (undecided<=1 && sumLabel != blobNode.getLabel()){
                        switch (sumLabel){
                            case UNCLEAR -> {}
                            case null -> {}
                            case DEAD_END, INPUT, OUTPUT -> {
                                blobNode.setLabel(sumLabel);
                                anythingChanged = true;
                            }
                        }
                    }
                }

            }
        }

    }

    public PipeNode parseConnection(LevelBlockFace face, int pipeLength){

        if((face.getBlockState().getBlock() instanceof OmniPipeBlock)){
            return blobNode(face.getLevel(),face.getPos(), face);
        }

        if((face.getBlockState().getBlock() instanceof FluidNetworkTarget target)){
            PipeNode accessedNode = target.getNode(face);
            if(accessedNode != null) {
                return accessedNode;
            }
            return new PipeNodeDeadEnd(face.getPos(),face.getLevel());
        }

        BlockState state = face.getBlockState();

        if(pipeLength>0 && (state.isAir() || state.hasProperty(BlockStateProperties.WATERLOGGED))){
            return new PipeNodeOutputDrain(face.getPos(), face.getLevel());
        }

        return new PipeNodeDeadEnd(face.getPos(),face.getLevel());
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
            if(!(state.getBlock() instanceof VisibleFluidTubeBlock tubeBlock)) {
                break;
            }
            if(state.getValue(BlockStateProperties.AXIS) != axis) {
                break;
            }

            checkDist++;
        }

        PipeNode otherNode = parseConnection(face.getOpposite(checkDist-1),checkDist-1);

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

        if(otherNode != null) {
            otherNode.joinSpan(span);
        }
        if(fromNode != null) {
            fromNode.joinSpan(span);
        }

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

    private record PendingChange(Level level, BlockPos pos){}

    private static final List<PendingChange> PENDING_UPDATES = new ArrayList<>();


    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        PENDING_UPDATES.add(new PendingChange((Level) event.getLevel(), event.getPos()));
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event) {
        for(Direction direction : Direction.values()) {
            PENDING_UPDATES.add(new PendingChange((Level) event.getLevel(), event.getPos().relative(direction)));
        }
    }


    @SubscribeEvent
    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_UPDATES.isEmpty()) {
            return;
        }

        var updates = new ArrayList<>(PENDING_UPDATES);
        PENDING_UPDATES.clear();

        for (PendingChange update : updates) {
            NetworkStatusMaybeChanged(
                    update.level(),
                    update.pos()
            );
        }
    }


}
