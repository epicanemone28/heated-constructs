package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import static asof.heated_constructs.RegisterMisc.COAL_GENERATOR_BLOCK_ENTITY;

public class ScarmetalSawBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;
    public int fuelAmount = 0;

    public ScarmetalSawBlockEntity(BlockPos pos, BlockState blockState) {
        super(COAL_GENERATOR_BLOCK_ENTITY.get(), pos, blockState);
    }

    @Override
    public void leftNetwork(HeatNetwork network) {
        this.network = null;
    }

    @Override
    public void joinedNewNetwork(HeatNetwork network) {
        this.network = network;
    }

    @Override
    public HeatNetwork getCurrentNetwork() {
        return this.network;
    }

    @Override
    public void networkStatusChanged() {

    }

    @Override
    public int getDrain() {
        return 0;
    }

    @Override
    public int getProduction() {
        return this.fuelAmount > 0 ? 1 : 0;
    }

    public void click(Level level, BlockPos pos, ItemStack item, Player player){
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ScarmetalSawBlockEntity coalGen) {
        if(coalGen.network == null) return;

        if(coalGen.fuelAmount>0){
            coalGen.fuelAmount--;
            if(coalGen.fuelAmount == 0){
                coalGen.network.notifyChange(level);
            }
        }
    }
}
