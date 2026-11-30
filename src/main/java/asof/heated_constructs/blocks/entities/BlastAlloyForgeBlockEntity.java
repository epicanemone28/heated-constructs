package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Optional;

import static asof.heated_constructs.RegisterMisc.BLAST_ALLOY_FORGE_BLOCK_ENTITY;

public class BlastAlloyForgeBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;
    public int cookingTime = 0;
    private ResourceLocation currentRecipe;

    NonNullList<ItemStack> items = NonNullList.withSize(9,ItemStack.EMPTY);

    public BlastAlloyForgeBlockEntity(BlockPos pos, BlockState blockState) {
        super(BLAST_ALLOY_FORGE_BLOCK_ENTITY.get(), pos, blockState);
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
        return this.currentRecipe != null ? 30 : 0;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){
        BlockPos pos = event.pos();
        ItemStack item = event.item();
        BlockState state = getBlockState();

        Direction face = event.hitResult().getDirection();
        if(event.player().isShiftKeyDown() && event.hand() != InteractionHand.OFF_HAND){
            boolean wasOpen = state.getValue(BlockStateProperties.OPEN);
            state = state.setValue(BlockStateProperties.OPEN,!wasOpen);
            level.playSound(
                null,pos,
                wasOpen?SoundEvents.IRON_DOOR_CLOSE:SoundEvents.IRON_DOOR_OPEN,
                SoundSource.BLOCKS,1,1
            );
            level.setBlock(pos,state,Block.UPDATE_ALL);
        }else{
            if(face == state.getValue(BlockStateProperties.HORIZONTAL_FACING)){
                for (int i = 0; i < this.items.size(); i++) {
                    ItemStack slotStack = this.items.get(i);
                    if(ItemStack.isSameItemSameComponents(slotStack,item)){
                        int toMove = Math.max(slotStack.getCount()+item.getCount(),item.getMaxStackSize())-slotStack.getCount();

                        slotStack.setCount(slotStack.getCount()+toMove);
                        item.shrink(toMove);
                    } else if (slotStack.isEmpty()) {
                        this.items.set(i,item.copyAndClear());
                    }
                }

                setChanged();
            }
        }


        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private void recipeFinished(SmeltingRecipe recipe){
    }

    public void tick(){
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, BlastAlloyForgeBlockEntity be) {
        be.tick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();
        super.loadAdditional(tag, registries);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        HeatNetwork.readNetworkData(this, tag, registries);

        if(tag.contains("current_recipe")){
            this.currentRecipe = ResourceLocation.parse(tag.getString("current_recipe"));
            if(manager.byKey(this.currentRecipe).isEmpty()) this.currentRecipe = null;
        }
        this.cookingTime = tag.getInt("cooking_time");

    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        HeatNetwork.writeNetworkData(this, tag, registries);

        if(this.currentRecipe != null){
            tag.putString("current_recipe",this.currentRecipe.toString());
        }
        tag.putInt("cooking_time",this.cookingTime);


    }
}
