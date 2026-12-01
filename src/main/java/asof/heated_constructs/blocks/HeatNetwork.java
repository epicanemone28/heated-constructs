package asof.heated_constructs.blocks;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.interfaces.HeatConductingBlock;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@EventBusSubscriber(modid = MODID)
public class HeatNetwork {
    HashSet<BlockPos> positions;
    UUID networkID;
    static HashMap<UUID,HeatNetwork> allNetworks = new HashMap<>();

    int totalProvided = 0;
    int totalConsumed = 0;

    HeatLevel currentHeatLevel = null;

    public HeatLevel calculateHeatLevel(){
        if(totalProvided >= totalConsumed * 4 && totalProvided > 40) return HeatLevel.GLOWING;
        if(totalProvided >= totalConsumed * 2 && totalProvided > 20) return HeatLevel.SMOLDERING;
        if(totalProvided > 0) return HeatLevel.HEATED;
        return HeatLevel.UNHEATED;
    }

    public HeatNetwork(UUID networkID) {
        this.networkID = networkID;
        allNetworks.put(this.networkID,this);
    }

    public HeatNetwork(){
        this(UUID.randomUUID());
    }

    public void notifyChange(LevelAccessor level){

        int prevConsumed = totalConsumed;
        int prevProvided = totalProvided;
        totalConsumed = 0;
        totalProvided = 0;
        for(BlockPos pos : positions){
            if(level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock){
                this.totalConsumed += heatBlock.getDrain();
                this.totalProvided += heatBlock.getProduction();
            }
        }

        HeatLevel newHeatLevel = this.calculateHeatLevel();

        if(newHeatLevel != currentHeatLevel){
            currentHeatLevel = newHeatLevel;

            for(BlockPos pos : positions){
                BlockState state = level.getBlockState(pos);
                if(!state.hasProperty(heatLevelProperty)) continue;

                state = state.setValue(heatLevelProperty,newHeatLevel);
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        }

        for(BlockPos pos : positions){
            if(level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock) {
                heatBlock.networkStatusChanged();
            }
        }
    }

    boolean canRun(){
        return totalConsumed <= totalProvided;
    }

    public static HashSet<BlockPos> recursiveScan(HashSet<BlockPos> visitedBlocks, BlockPos pos, LevelAccessor level, @Nullable Direction sourceDir){
        if(visitedBlocks.contains(pos)) return visitedBlocks;

        BlockState state = level.getBlockState(pos);
        if(state.getBlock() instanceof HeatConductingBlock heatConductingBlock){
            if(sourceDir != null && !heatConductingBlock.faceConductive(state,sourceDir.getOpposite())) return visitedBlocks;

            visitedBlocks.add(pos);
            for(Direction dir : Direction.values()) {
                if(!heatConductingBlock.faceConductive(state,dir)) continue;

                recursiveScan(visitedBlocks, pos.relative(dir), level, dir);
            }
        }
        return visitedBlocks;
    }

    public static void writeNetworkData(HeatNetworkMember block, CompoundTag tag){
        HeatNetwork network = block.getCurrentNetwork();
        if(network != null){
            tag.putUUID("networkId",network.networkID);
            tag.putInt("heatNetworkConsumed",network.totalConsumed);
            tag.putInt("heatNetworkProvided",network.totalProvided);
        }
    }

    public static void readNetworkData(Level level, BlockPos pos, CompoundTag tag){
        if(level.isClientSide) return;

        HeatNetwork network;
        if(tag.contains("networkId")){
            UUID networkId = tag.getUUID("networkId");
            if(allNetworks.containsKey(networkId)){
                network = allNetworks.get(networkId);
            }else{
                network = new HeatNetwork(networkId);
            }

        }else{
            network = new HeatNetwork();
        }
        HashSet<BlockPos> positions = recursiveScan(new HashSet<>(),pos,level,null);
        network.updateStructure(positions,level);
    }

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
        LevelAccessor level = event.getLevel();
        HashSet<BlockPos> positions = recursiveScan(new HashSet<>(),event.getPos(),level,null);
        HeatNetwork network = new HeatNetwork();
        network.updateStructure(positions,level);
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
        LevelAccessor level = event.getLevel();
        BlockPos brokenPos = event.getPos();

        HeatNetwork unclaimedNetwork = null;

        if(level.getBlockEntity(brokenPos) instanceof HeatNetworkMember heatBlock) {
            unclaimedNetwork = heatBlock.getCurrentNetwork();
        }

        HashSet<BlockPos> positions = new HashSet<>();

        for(Direction dir : Direction.values()) {
            if(positions.contains(brokenPos.relative(dir))) continue;

            HashSet<BlockPos> dirBlocks = new HashSet<>();
            dirBlocks.add(brokenPos);

            recursiveScan(dirBlocks,brokenPos.relative(dir),level,null);
            dirBlocks.remove(brokenPos);

            positions.addAll(dirBlocks);

            if(!dirBlocks.isEmpty()){
                HeatNetwork assignedNetwork;
                if(unclaimedNetwork != null){
                    assignedNetwork = unclaimedNetwork;
                    unclaimedNetwork = null;
                } else {
                    assignedNetwork = new HeatNetwork();
                }

                assignedNetwork.updateStructure(dirBlocks,level);


            }

        }
    }

    private void updateStructure(HashSet<BlockPos> positions, LevelAccessor level) {
        totalConsumed = 0;
        totalProvided = 0;
        this.positions = positions;

        for(BlockPos pos : positions){
            if(level.getBlockEntity(pos) instanceof HeatNetworkMember heatBlock){
                this.totalConsumed += heatBlock.getDrain();
                this.totalProvided += heatBlock.getProduction();
            }
        }

        for(BlockPos pos : positions){
            if(level.getBlockEntity(pos) instanceof HeatNetworkMember member){
                if(member.getCurrentNetwork() != this){
                    member.leftNetwork(member.getCurrentNetwork());
                    member.joinedNewNetwork(this);
                }
            }
        }

        this.notifyChange(level);
    }
}
