package asof.heated_constructs.blocks.machines.shunt_depot;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterIndustryBlocks.SHUNT_DEPOT_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class ShuntDepotBlockEntity extends AbstractHeatMachineBlockEntity {
    public static int inputSlot = 0;

    public ShuntDepotBlockEntity(BlockPos pos, BlockState blockState) {
        super(SHUNT_DEPOT_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(4,ItemStack.EMPTY);
    }

    public int getSpeedModifier(HeatLevel level){
        return switch (level){
            case FROZEN -> 0;
            case CHILLED -> 0;
            case UNHEATED -> 0;
            case HEATED -> 1;
            case SMOLDERING -> 2;
            case GLOWING -> 3;
        };
    }

    @Override
    public void onNetworkChanged() {
        super.onNetworkChanged();
        setChanged();
    }

    @Override
    public int getDrain() {
        return this.items.get(inputSlot).getCount() > 0 ? 4 : 1;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){
        BlockPos pos = event.pos();
        ItemStack item = event.item();


        Direction dir = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Vec3 loc = event.hitResult().getLocation();
        int selectedPos = (int) (dir.getAxis().choose((loc.x%1+1)%1,0, (loc.z%1+1)%1) * 4);
        if(dir.getAxisDirection() == Direction.AxisDirection.POSITIVE) selectedPos = 3 - selectedPos;

        selectedPos = Math.clamp(selectedPos,0,3);

        ItemStack currentInput = this.items.get(selectedPos);
        if(currentInput.isEmpty() && item.isEmpty()){
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        if(!currentInput.isEmpty()){
            if(!level.isClientSide()){
                ItemEntity entity = new ItemEntity(level,loc.x,loc.y,loc.z,currentInput.copyAndClear());
                entity.setPickUpDelay(3);
                level.addFreshEntity(entity);
            }
        }

        this.items.set(selectedPos,item.copyAndClear());

        networkCircumstancesChanged();
        updateStuff();
        return ItemInteractionResult.CONSUME;
    }


    public void tick(){
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, ShuntDepotBlockEntity be) {
        be.tick();
    }

    public void animateTick(){

    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        ServerHeatNetwork.readNetworkData(this,level,worldPosition,tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        ServerHeatNetwork.writeNetworkData(this,tag);
    }

    // Create an update tag here, like above.
    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
