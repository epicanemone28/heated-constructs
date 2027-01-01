package asof.heated_constructs.network.heat;

import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.network.heat.connection.HeatConductingBlock;
import asof.heated_constructs.network.heat.connection.HeatNetworkMember;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

import javax.annotation.Nullable;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public class ServerHeatNetwork implements HeatNetwork {
    static HashMap<UUID, ServerHeatNetwork> allNetworks = new HashMap<>();
    HashSet<BlockPos> positions = new HashSet<>();
    UUID networkID;
    int totalProvided = 0;
    int totalConsumed = 0;

    HeatLevel currentHeatLevel = null;

    public ServerHeatNetwork(UUID networkID) {
        this.networkID = networkID;
        allNetworks.put(this.networkID, this);
    }

    public ServerHeatNetwork() {
        this(UUID.randomUUID());
    }

    public static HashSet<BlockPos> recursiveScan(
            HashSet<BlockPos> visitedBlocks,
            BlockPos pos,
            LevelAccessor level,
            @Nullable Direction sourceDir
    ) {
        // A long cable must not consume one Java stack frame per block.
        record Step(BlockPos pos, Direction from) {}
        var pending = new ArrayDeque<Step>();
        pending.push(new Step(pos, sourceDir));
        while (!pending.isEmpty()) {
            Step step = pending.pop();
            if (visitedBlocks.contains(step.pos())) {
                continue;
            }
            BlockState state = level.getBlockState(step.pos());
            if (!(state.getBlock() instanceof HeatConductingBlock conductor)) {
                continue;
            }
            if (step.from() != null
                    && !conductor.faceConductive(state, step.from().getOpposite())) {
                continue;
            }

            visitedBlocks.add(step.pos());
            for (Direction dir : Direction.values()) {
                if (conductor.faceConductive(state, dir)) {
                    pending.push(new Step(step.pos().relative(dir), dir));
                }
            }
        }
        return visitedBlocks;
    }

    public static void writeNetworkData(
            HeatNetworkMember block,
            CompoundTag tag
    ) {
        HeatNetwork blockCurrentNetwork = block.getCurrentNetwork();
        if (blockCurrentNetwork instanceof ServerHeatNetwork network) {
            tag.putUUID("networkId", network.networkID);
            tag.putInt("heatNetworkConsumed", network.totalConsumed);
            tag.putInt("heatNetworkProvided", network.totalProvided);
            tag.putInt("heatNetworkSize", network.getSize());
        }
    }

    public static void readNetworkData(
            AbstractHeatMachineBlockEntity entity,
            Level level,
            BlockPos pos,
            CompoundTag tag
    ) {
        if (level != null && level.isClientSide) {
            if (tag.hasUUID("networkId")) {
                entity.joinedNewNetwork(new ClientHeatNetwork(tag.getUUID("networkId"), tag.getInt("heatNetworkSize")));
            }
            return;
        }

        ServerHeatNetwork network;
        if (tag.hasUUID("networkId")) {
            UUID networkId = tag.getUUID("networkId");
            if (allNetworks.containsKey(networkId)) {
                network = allNetworks.get(networkId);
            } else {
                network = new ServerHeatNetwork(networkId);
            }

        } else {
            network = new ServerHeatNetwork();
        }

        entity.joinedNewNetwork(network);

        if (level != null) {
            HashSet<BlockPos> positions = recursiveScan(new HashSet<>(), pos, level, null);
            network.updateStructure(positions, level);
        }
    }

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getState().getBlock() instanceof HeatConductingBlock)) {
            return;
        }
        rebuildAt(event.getLevel(), event.getPos());
    }

    /** Reconnects a heat source and its neighbors after placement, including programmatic builds. */
    public static void rebuildAt(
            LevelAccessor level,
            BlockPos pos
    ) {
        HashSet<BlockPos> positions = recursiveScan(new HashSet<>(), pos, level, null);
        ServerHeatNetwork network = new ServerHeatNetwork();
        network.updateStructure(positions, level);
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof HeatConductingBlock)) {
            return;
        }
        LevelAccessor level = event.getLevel();
        BlockPos brokenPos = event.getPos();

        ServerHeatNetwork unclaimedNetwork = null;

        if (level.getBlockEntity(brokenPos) instanceof HeatNetworkMember heatBlock) {
            unclaimedNetwork = (ServerHeatNetwork) heatBlock.getCurrentNetwork();
        }

        HashSet<BlockPos> positions = new HashSet<>();

        for (Direction dir : Direction.values()) {
            if (positions.contains(brokenPos.relative(dir))) {
                continue;
            }

            HashSet<BlockPos> dirBlocks = new HashSet<>();
            dirBlocks.add(brokenPos);

            recursiveScan(dirBlocks, brokenPos.relative(dir), level, null);
            dirBlocks.remove(brokenPos);

            positions.addAll(dirBlocks);

            if (!dirBlocks.isEmpty()) {
                ServerHeatNetwork assignedNetwork;
                if (unclaimedNetwork != null) {
                    assignedNetwork = unclaimedNetwork;
                    unclaimedNetwork = null;
                } else {
                    assignedNetwork = new ServerHeatNetwork();
                }

                assignedNetwork.updateStructure(dirBlocks, level);
            }
        }
    }

    public HeatLevel calculateHeatLevel() {
        if (totalProvided >= totalConsumed * 4 && totalProvided > 40) {
            return HeatLevel.GLOWING;
        }
        if (totalProvided >= totalConsumed * 2 && totalProvided > 20) {
            return HeatLevel.SMOLDERING;
        }
        if (totalProvided > 0) {
            return HeatLevel.HEATED;
        }
        return HeatLevel.UNHEATED;
    }

    public int getSize() {
        return this.positions.size();
    }

    public void notifyChange(LevelAccessor level) {
        if (level.isClientSide()) {
            throw new RuntimeException("it should be impossible for a ServerHeatNetwork to exist on the client!");
        }

        int prevConsumed = totalConsumed;
        int prevProvided = totalProvided;
        totalConsumed = 0;
        totalProvided = 0;

        for (BlockPos pos : positions) {
            if (level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock) {
                this.totalConsumed += heatBlock.getDrain();
                this.totalProvided += heatBlock.getProduction();
            }
        }

        HeatLevel newHeatLevel = this.calculateHeatLevel();

        if (newHeatLevel != currentHeatLevel) {
            currentHeatLevel = newHeatLevel;

            for (BlockPos pos : positions) {
                BlockState state = level.getBlockState(pos);
                if (!state.hasProperty(HEAT_LEVEL)) {
                    continue;
                }

                state = state.setValue(HEAT_LEVEL, newHeatLevel);
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        }

        for (BlockPos pos : positions) {
            if (level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock) {
                heatBlock.onNetworkChanged();
            }
        }
    }

    private void updateStructure(
            HashSet<BlockPos> positions,
            LevelAccessor level
    ) {
        totalConsumed = 0;
        totalProvided = 0;
        this.positions = positions;

        for (BlockPos pos : positions) {
            if (level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock) {
                this.totalConsumed += heatBlock.getDrain();
                this.totalProvided += heatBlock.getProduction();
            }
        }

        for (BlockPos pos : positions) {
            if (level.getBlockEntity(pos) instanceof HeatNetworkMember member) {
                if (member.getCurrentNetwork() != this) {
                    member.leftNetwork(member.getCurrentNetwork());
                    member.joinedNewNetwork(this);
                }
            }
        }

        this.notifyChange(level);
    }
}
