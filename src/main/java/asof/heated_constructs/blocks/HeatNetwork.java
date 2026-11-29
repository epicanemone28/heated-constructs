package asof.heated_constructs.blocks;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.entities.HeatNetworkReferenceBlockEntity;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashSet;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@EventBusSubscriber(modid = MODID)
public class HeatNetwork {
    HashSet<BlockPos> positions;

    int totalProvided = 0;
    int totalConsumed = 0;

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

        HeatLevel heatLevel = HeatLevel.UNHEATED;

        if(totalProvided >= 5){
            heatLevel = HeatLevel.GLOWING;
        }else if(totalProvided >= 2){
            heatLevel = HeatLevel.SMOLDERING;
        }else if(totalProvided >= 1){
            heatLevel = HeatLevel.HEATED;
        }

        for(BlockPos pos : positions){
            BlockState state = level.getBlockState(pos);
            state = state.setValue(heatLevelProperty,heatLevel);
            level.setBlock(pos, state, Block.UPDATE_ALL);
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

    @SubscribeEvent
    private static void blockPlaced(BlockEvent.EntityPlaceEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
        LevelAccessor level = event.getLevel();
        HashSet<BlockPos> positions = recursiveScan(new HashSet<>(),event.getPos(),level);
        HeatLevel heatLevel = HeatLevel.values()[(int) Math.floor(Math.random()*4)];
        HeatNetwork network = new HeatNetwork();
        network.updateStructure(positions,level);
    }

    @SubscribeEvent
    private static void blockBroken(BlockEvent.BreakEvent event){
        if(!(event.getState().getBlock() instanceof HeatConductingBlock)) return;
        LevelAccessor level = event.getLevel();
        BlockPos brokenPos = event.getPos();

        HeatNetwork unclaimedNetwork = null;

        if(level.getBlockEntity(brokenPos) instanceof HeatNetworkReferenceBlockEntity heatBlock) {
            unclaimedNetwork = heatBlock.network;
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
