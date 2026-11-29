package asof.heated_constructs.blocks;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashSet;
import java.util.UUID;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@EventBusSubscriber(modid = MODID)
public class HeatNetwork {
    HashSet<BlockPos> positions;
    UUID networkID;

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

    public static HashSet<BlockPos> recursiveScan(HashSet<BlockPos> visitedBlocks, BlockPos pos, LevelAccessor level){
        if(visitedBlocks.contains(pos)) return visitedBlocks;

        if(level.getBlockState(pos).getBlock() instanceof HeatConductingBlock heatConductingBlock){
            visitedBlocks.add(pos);
            for(Direction dir : Direction.values()) {
                recursiveScan(visitedBlocks, pos.relative(dir), level);
            }
        }
        return visitedBlocks;
    }

    public static void writeNetworkData(HeatNetworkMember block, CompoundTag tag, HolderLookup.Provider registries){
        HeatNetwork network = block.getCurrentNetwork();
        if(network != null){
            tag.putUUID("network_id",network.networkID);
            tag.putInt("heat_consumed_network",network.totalConsumed);
            tag.putInt("heat_provided_network",network.totalProvided);
        }
    }

    public static void readNetworkData(HeatNetworkMember block, CompoundTag tag, HolderLookup.Provider registries){
        if(tag.contains("network_id")){
            // joining networks sounds reaaly hard, unfortunately.
        }else{
            block.leftNetwork(null);
        }
    }

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
        LevelAccessor level = event.getLevel();
        HashSet<BlockPos> positions = recursiveScan(new HashSet<>(),event.getPos(),level);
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

            recursiveScan(dirBlocks,brokenPos.relative(dir),level);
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
