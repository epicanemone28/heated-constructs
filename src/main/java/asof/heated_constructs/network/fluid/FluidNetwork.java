package asof.heated_constructs.network.fluid;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.config.HeatedConstructsConfig;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeBlock;
import asof.heated_constructs.network.fluid.connection.FluidNetworkBlob;
import asof.heated_constructs.network.fluid.connection.FluidNetworkTarget;
import asof.heated_constructs.network.fluid.graph.PipeNode;
import asof.heated_constructs.network.fluid.graph.PipeSpan;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeBlob;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeDeadEnd;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeInput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutputDrain;
import asof.heated_constructs.util.LevelBlockFace;
import asof.heated_constructs.util.Utils;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.slf4j.Logger;

import java.util.*;
import java.util.ArrayDeque;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Server-side graph for a connected set of loaded tubes, junctions and machine ports.
 * Adjacent junctions share a node. Each straight stretch of pipe becomes one span.
 * Topology changes rebuild the graph, while rate changes reuse its connections.
 */
@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public class FluidNetwork {
    /**
     * Immutable snapshot shared by positions on the same span.
     *
     * @param supply total offered supply in b/h, counting each producer position once
     * @param size number of tubes and junction blocks, excluding machines
     * @param direction world direction, or null when no single direction applies
     * @param local unsigned routed supply in b/h, or NaN at junctions and unresolved splits
     */
    public record Info(
            Fluid fluid,
            boolean mixed,
            boolean active,
            double supply,
            int size,
            Direction direction,
            double local) {}

    private static final class Index {
        final Map<BlockPos, Info> info = new HashMap<>();
        final Set<BlockPos> pending = new HashSet<>();
    }

    private static final Map<Level, Index> INDEX = new WeakHashMap<>();
    private static final Direction[] DIRECTIONS = Direction.values();
    private Level level;

    private static Index index(Level level) {
        return INDEX.computeIfAbsent(level, ignored -> new Index());
    }

    /** Returns the last server snapshot, or null before the next rebuild. Never loads chunks. */
    public static Info lookup(
            Level level,
            BlockPos pos
    ) {
        Index index = INDEX.get(level);
        return index == null ? null : index.info.get(pos);
    }

    // a temporary list of block faces that are yet to be checked for a pipe/component
    private final List<PendingFace> pendingFaces = new ArrayList<>();
    private final HashSet<LevelBlockFace> seenFaces = new HashSet<>();
    public Fluid currentFluid;
    public HashMap<BlockPos, PipeNodeBlob> blobNodePosMap = new HashMap<>();
    Set<PipeNode> nodes = new HashSet<>();
    Set<PipeSpan> spans = new HashSet<>();

    public static void NetworkStatusMaybeChanged(
            Level level,
            BlockPos pos
    ) {
        if (level.isClientSide || !level.isLoaded(pos)) {
            return;
        }
        Block block = level.getBlockState(pos).getBlock();
        switch (block) {
            case FluidNetworkTarget target -> {
                for (Direction direction : DIRECTIONS) {
                    if (!target.acceptsConnection(level.getBlockState(pos), direction)) {
                        continue;
                    }
                    var face = new LevelBlockFace(level, pos, direction);
                    new FluidNetwork().initFromProducer(face);
                }
            }
            case FluidNetworkBlob fluidNetworkBlob -> new FluidNetwork().initFromBlob(level, pos);
            case VisibleFluidTubeBlock visibleFluidTubeBlock -> new FluidNetwork().initFromPipe(level, pos);
            default -> {
            }
        }
    }

    private static boolean relevant(BlockState state) {
        return state.getBlock() instanceof VisibleFluidTubeBlock
                || state.getBlock() instanceof FluidNetworkBlob
                || state.getBlock() instanceof FluidNetworkTarget;
    }

    @SubscribeEvent
    private static void changed(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        Index index = index(level);
        index.info.remove(pos);
        if (relevant(event.getState())) {
            index.pending.add(pos.immutable());
        }
        for (Direction direction : event.getNotifiedSides()) {
            BlockPos next = pos.relative(direction);
            if (level.isLoaded(next) && relevant(level.getBlockState(next))) {
                index.pending.add(next);
            }
        }
    }

    @SubscribeEvent
    private static void loadedChunk(ChunkEvent.Load event) {
        if (event.getChunk() instanceof LevelChunk chunk && !chunk.getLevel().isClientSide) {
            scan(chunk, true);
        }
    }

    @SubscribeEvent
    private static void unloadedChunk(ChunkEvent.Unload event) {
        if (event.getChunk() instanceof LevelChunk chunk && !chunk.getLevel().isClientSide) {
            scan(chunk, false);
        }
    }

    private static void scan(
            LevelChunk chunk,
            boolean loading
    ) {
        // TODO: Benchmark section scans against a per-chunk pipe index on dense factory saves.
        Index index = index(chunk.getLevel());
        ChunkPos origin = chunk.getPos();
        for (int i = 0; i < chunk.getSections().length; i++) {
            LevelChunkSection section = chunk.getSection(i);
            if (!section.maybeHas(FluidNetwork::relevant)) {
                continue;
            }
            int base = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int n = 0; n < 4096; n++) {
                int x = n & 15, y = n >> 8, z = n >> 4 & 15;
                if (!relevant(section.getBlockState(x, y, z))) {
                    continue;
                }
                BlockPos pos = origin.getBlockAt(x, base + y, z);
                if (loading) {
                    index.pending.add(pos);
                } else {
                    index.info.remove(pos);
                }
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos next = pos.relative(dir);
                    if ((next.getX() >> 4) != origin.x || (next.getZ() >> 4) != origin.z) {
                        index.pending.add(next);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    private static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide) {
            INDEX.remove(level);
        }
    }

    @SubscribeEvent
    private static void tick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Set<BlockPos> pending = index(level).pending;
            if (pending.isEmpty()) {
                continue;
            }
            for (BlockPos pos : List.copyOf(pending)) {
                if (pending.remove(pos)) {
                    NetworkStatusMaybeChanged(level, pos);
                }
            }
        }
    }

    public void inputChanged(PipeNodeInput input) {
        if (input.getNetwork() == this && level != null && !level.isClientSide) {
            recomputeFluid();
        }
    }

    private void recomputeFluid() {
        calculateFlowInfo();
        for (PipeNode node : nodes) {
            if (node instanceof PipeNodeOutput output) {
                output.fluidChanged(currentFluid);
            }
        }
        Index index = index(level);
        int size = blobNodePosMap.size();
        for (PipeSpan span : spans) {
            size += span.pipeCount;
        }
        var junction = new Info(currentFluid, mixed, active, supply, size, null, Double.NaN);
        for (BlockPos pos : blobNodePosMap.keySet()) {
            index.info.put(pos, junction);
            index.pending.remove(pos);
        }
        for (PipeSpan span : spans) {
            Direction dir = span.getDirection();
            Direction direction =
                    switch (span.flowDir) {
                        case POSITIVE -> dir;
                        case NEGATIVE -> dir.getOpposite();
                        default -> null;
                    };
            var info = new Info(currentFluid, mixed, active, supply, size, direction, Math.abs(span.signedSupply));
            for (int i = 0; i < span.pipeCount; i++) {
                BlockPos pos = span.start.relative(dir, i);
                index.info.put(pos, info);
                index.pending.remove(pos);
            }
            span.syncFluidData();
        }
    }

    // Queue each face once, including when a loop returns to its starting junction.
    private void markAsPending(
            LevelBlockFace face,
            PipeNode sourceNode
    ) {
        if (!seenFaces.add(face)) {
            return;
        }

        pendingFaces.add(new PendingFace(face, sourceNode));
    }

    public PipeNodeBlob blobNode(
            Level level,
            BlockPos startPos,
            @Nullable LevelBlockFace enteredFace
    ) {

        // handles loops without introducing extra redundant blob nodes that break things
        if (blobNodePosMap.containsKey(startPos)) {
            return blobNodePosMap.get(startPos);
        }

        Deque<BlockPos> toCheck = new ArrayDeque<>();
        toCheck.add(startPos);

        Logger logger = LogUtils.getLogger();
        if (HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("processing blob from {}", startPos);
        }
        int checkedPositionCount = 0;

        PipeNodeBlob node = new PipeNodeBlob();
        this.nodes.add(node);

        while (!toCheck.isEmpty()) {
            checkedPositionCount++;
            BlockPos pos = toCheck.removeFirst();
            if (blobNodePosMap.putIfAbsent(pos, node) != null) {
                continue;
            }

            for (Direction dir : Direction.values()) {
                BlockPos relPos = pos.relative(dir);
                if (!level.isLoaded(relPos) || blobNodePosMap.containsKey(relPos)) {
                    continue;
                }

                if (level.getBlockState(relPos).getBlock() instanceof FluidNetworkBlob) {
                    if (HeatedConstructsConfig.excessiveDebugLogging) {
                        logger.info("added {}", relPos);
                    }
                    toCheck.add(relPos);
                } else {
                    LevelBlockFace face = new LevelBlockFace(level, pos, dir);
                    if (!face.equals(enteredFace)) {
                        markAsPending(face, node);
                    }
                }
            }
        }

        if (HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info("checked {} blocks", checkedPositionCount);
        }

        return node;
    }

    public void clearData() {
        this.nodes.clear();
        this.spans.clear();
        this.blobNodePosMap.clear();
        this.pendingFaces.clear();
        this.seenFaces.clear();

        this.currentFluid = Fluids.EMPTY;
    }

    public void initFromProducer(LevelBlockFace originNodeLocation) {
        clearData();
        level = originNodeLocation.getLevel();

        PipeNode node = parseConnection(originNodeLocation, 0);
        this.nodes.add(node);

        markAsPending(originNodeLocation, node);

        processNetwork();
    }

    public void initFromBlob(
            Level level,
            BlockPos blobOrigin
    ) {
        clearData();
        this.level = level;

        PipeNode node = blobNode(level, blobOrigin, null);
        this.nodes.add(node);

        processNetwork();
    }

    public void initFromPipe(
            Level level,
            BlockPos pos
    ) {
        clearData();
        this.level = level;
        Logger logger = LogUtils.getLogger();

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof VisibleFluidTubeBlock fluidTubeBlock)) {
            return;
        }
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Direction negative = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);

        int i = 0;
        while (level.isLoaded(pos.relative(negative, i + 1))
                && VisibleFluidTubeBlock.isAligned(
                        level.getBlockState(pos.relative(negative, i + 1)), axis)) {
            i++;
        }

        LevelBlockFace face = new LevelBlockFace(level, pos.relative(negative, i + 1), positive);

        int i2 = 0;
        while (loaded(face.getOpposite(i2))
                && VisibleFluidTubeBlock.isAligned(face.getOpposite(i2).getBlockState(), axis)) {
            i2++;
        }

        PipeNode node = parseConnection(face, i2);
        if (HeatedConstructsConfig.excessiveDebugLogging) {
            logger.info(
                    "initializing pipe with negative node position @{} facing {} and length {}",
                    face.getPos(),
                    face.getFace(),
                    i2);
        }
        markAsPending(face, node);
        processNetwork();
    }

    /** Resolves queued faces and publishes the completed graph in one pass. */
    public void processNetwork() {
        Set<LevelBlockFace> completed = new HashSet<>();
        for (int i = 0; i < pendingFaces.size(); i++) {
            PendingFace face = pendingFaces.get(i);
            if (completed.contains(face.face)) {
                continue;
            }
            PipeSpan span = parseSpanFromBlock(face.face, face.node);
            completed.add(face.face.getOpposite(span.pipeCount));
            if (span.pipeCount == 0 && span.getOther(face.node) instanceof PipeNodeDeadEnd) {
                face.node.leaveSpan(span);
                continue;
            }
            span.network = this;

            this.nodes.add(span.negative);
            this.nodes.add(span.positive);
            this.spans.add(span);
        }

        recomputeFluid();
    }

    private static boolean loaded(LevelBlockFace face) {
        return face.getLevel().isLoaded(face.getPos());
    }

    private boolean mixed;
    private boolean active;
    private double supply;

    /**
     * Balances active inputs against a single outlet when one exists. A leaf with a known
     * balance fixes its remaining edge. Competing outlets and cycles can leave unresolved
     * edges, which retain NaN instead of implying an equal split or zero flow.
     */
    public void calculateFlowInfo() {
        currentFluid = Fluids.EMPTY;
        mixed = false;
        supply = 0;
        var inputs = new HashMap<BlockPos, PipeNodeInput>();
        var outputs = new HashSet<PipeNode>();
        var balance = new HashMap<PipeNode, Double>();
        for (PipeNode node : nodes) {
            if (!node.enabled()) {
                continue;
            }
            if (node instanceof PipeNodeOutput) {
                outputs.add(node);
            }
            if (node instanceof PipeNodeInput input
                    && input.fluid != Fluids.EMPTY
                    && input.flowRate > 0
                    && Double.isFinite(input.flowRate)) {
                mixed |= currentFluid != Fluids.EMPTY && currentFluid != input.fluid;
                currentFluid = input.fluid;
                PipeNodeInput previous = inputs.putIfAbsent(input.actorPosition, input);
                if (previous == null) {
                    supply += input.flowRate;
                    balance.put(input, input.flowRate);
                } else {
                    balance.put(previous, Double.NaN);
                    balance.put(input, Double.NaN);
                }
            }
        }
        if (mixed) {
            currentFluid = Fluids.EMPTY;
        }
        active = currentFluid != Fluids.EMPTY && !outputs.isEmpty();
        // TODO: Use accepted outlet rates here when machines report their actual demand.
        for (PipeNode output : outputs) {
            balance.put(output, outputs.size() == 1 ? -supply : Double.NaN);
        }

        // Peel leaves. Only a last remaining edge has a forced balance.
        var edges = new HashMap<PipeNode, Set<PipeSpan>>();
        for (PipeSpan span : spans) {
            span.signedSupply = active ? Double.NaN : 0;
            span.flowDir = active ? FlowDirection.MIXED : FlowDirection.STANDSTILL;
            if (!active || span.negative == span.positive) {
                continue;
            }
            edges.computeIfAbsent(span.negative, k -> new HashSet<>()).add(span);
            edges.computeIfAbsent(span.positive, k -> new HashSet<>()).add(span);
        }
        ArrayDeque<PipeNode> queue = new ArrayDeque<>(edges.keySet());
        while (!queue.isEmpty()) {
            PipeNode node = queue.remove();
            Set<PipeSpan> remaining = edges.get(node);
            double rate = balance.getOrDefault(node, 0d);
            if (remaining.size() != 1 || Double.isNaN(rate)) {
                continue;
            }
            PipeSpan span = remaining.iterator().next();
            PipeNode other = span.getOther(node);
            remaining.clear();
            edges.get(other).remove(span);
            balance.merge(other, rate, Double::sum);
            queue.add(other);
            span.signedSupply = node == span.negative ? rate : -rate;
            span.flowDir =
                    rate == 0
                            ? FlowDirection.STANDSTILL
                            : span.signedSupply > 0
                                    ? FlowDirection.POSITIVE
                                    : FlowDirection.NEGATIVE;
        }
        for (PipeSpan span : spans) {
            if (!Double.isNaN(span.signedSupply)) {
                continue;
            }
            if (outputs.contains(span.positive)) {
                span.flowDir = FlowDirection.POSITIVE;
            }
            if (outputs.contains(span.negative)) {
                span.flowDir = FlowDirection.NEGATIVE;
            }
        }
    }

    public PipeNode parseConnection(
            LevelBlockFace face,
            int pipeLength
    ) {

        if (!loaded(face)) {
            return new PipeNodeDeadEnd(face.getPos(), face.getLevel());
        }
        if (face.getBlockState().getBlock() instanceof FluidNetworkBlob) {
            return blobNode(face.getLevel(), face.getPos(), face);
        }

        if ((face.getBlockState().getBlock() instanceof FluidNetworkTarget target)) {
            PipeNode accessedNode = target.getNode(face);
            if (accessedNode != null) {
                return accessedNode;
            }
            return new PipeNodeDeadEnd(face.getPos(), face.getLevel());
        }

        BlockState state = face.getBlockState();

        if (pipeLength > 0
                && (state.isAir() || state.hasProperty(BlockStateProperties.WATERLOGGED))) {
            return new PipeNodeOutputDrain(face.getPos(), face.getLevel());
        }

        return new PipeNodeDeadEnd(face.getPos(), face.getLevel());
    }

    public PipeSpan parseSpanFromBlock(LevelBlockFace face) {
        if (face.getBlockState().getBlock() instanceof FluidNetworkTarget target) {
            return parseSpanFromBlock(face, target.getNode(face));
        } else {
            return parseSpanFromBlock(face, null);
        }
    }

    public PipeSpan parseSpanFromBlock(
            LevelBlockFace face,
            PipeNode fromNode
    ) {

        Axis axis = face.getFace().getAxis();
        boolean positive = Utils.isDirPositive(face.getFace());

        int checkDist = 1;

        while (loaded(face.getRelative(checkDist))) {
            BlockState state = face.getRelative(checkDist).getBlockState();
            if (!VisibleFluidTubeBlock.isAligned(state, axis)) {
                break;
            }

            checkDist++;
        }

        PipeNode otherNode = parseConnection(face.getOpposite(checkDist - 1), checkDist - 1);

        PipeSpan span;
        if (positive) {
            span = new PipeSpan(face.getRelative().getPos(), face.getLevel(), checkDist - 1, axis);
            span.negative = fromNode;
            span.positive = otherNode;
        } else {
            span = new PipeSpan(face.getRelative(checkDist - 1).getPos(), face.getLevel(), checkDist - 1, axis);
            span.negative = otherNode;
            span.positive = fromNode;
        }

        if (otherNode != null) {
            otherNode.joinSpan(span);
        }
        if (fromNode != null) {
            fromNode.joinSpan(span);
        }

        return span;
    }

    private record PendingFace(LevelBlockFace face, PipeNode node) {}
}
