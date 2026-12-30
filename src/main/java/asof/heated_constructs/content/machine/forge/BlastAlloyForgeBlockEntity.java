package asof.heated_constructs.content.machine.forge;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.network.heat.connection.HeatNetworkMember;
import asof.heated_constructs.network.heat.ServerHeatNetwork;
import asof.heated_constructs.util.ItemInteractionWrapper;
import asof.heated_constructs.recipe.forging.ForgeRecipeMatch;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.forging.RatioedRecipeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

import static asof.heated_constructs.registry.ModBlockEntities.BLAST_ALLOY_FORGE_BLOCK_ENTITY;
import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

public class BlastAlloyForgeBlockEntity extends AbstractHeatMachineBlockEntity implements HeatNetworkMember, IItemHandler {

    public List<ForgeRecipeMatch> currentRecipes = new ArrayList<>();

    public RatioedRecipeInput getInput(){
        return new RatioedRecipeInput(this.items);
    }

    public void recipeChanged(ForgingRecipe recipe){

    }

    public void recipeFinished(ForgingRecipe recipe){

    }

    public int cookingTime = 0;

    public BlastAlloyForgeBlockEntity(BlockPos pos, BlockState blockState) {
        super(BLAST_ALLOY_FORGE_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(9,ItemStack.EMPTY);
    }

    @Override
    public int getDrain() {
        return 16;
    }

    void processInputs(){
        List<ForgeRecipeMatch> matches = ForgeRecipeMatch.getAllRecipes(level.getRecipeManager(),level,items);

        for(ForgeRecipeMatch match : matches){
            List<ItemStack> inputItems = match.slots.stream().map(v->this.items.get(v)).toList();
            List<ItemStack> stacks = match.recipe.process(inputItems);
            for (int i = 0; i < match.slots.size(); i++) {
                this.items.set(match.slots.get(i),stacks.get(i));
            }
        }
    }

    public static BooleanProperty OPEN = BlockStateProperties.OPEN;
    public boolean doorClosed(){
        return !getBlockState().getValue(OPEN);
    }

    public ItemInteractionResult click(ItemInteractionWrapper event) {
        BlockPos pos = event.pos();
        BlockState state = getBlockState();
        Player player = event.player();

        boolean open = state.getValue(OPEN);

        Direction face = event.hitResult().getDirection();
        if (event.player().isShiftKeyDown() && event.hand() != InteractionHand.OFF_HAND) {

            if(open){
                currentRecipes = ForgeRecipeMatch.getAllRecipes(level.getRecipeManager(),level,items);
            }else{
                currentRecipes.clear();
            }

            level.playSound(
                    null, pos,
                    open ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN,
                    SoundSource.BLOCKS, 1, 1
            );

            level.setBlock(pos, state.setValue(OPEN, !open), Block.UPDATE_ALL);
            return ItemInteractionResult.CONSUME;
        } else {
            if (face == state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                if (open) {
                    event.player().openMenu(state.getMenuProvider(level, pos));
                } else {
                    player.displayClientMessage(Component.translatable("heated_constructs.message.blast_alloy_forge.menu_inaccessible_hatch"),true);
                }
            }
        }


        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public void tick(){
        if(doorClosed() && getBlockState().getValue(HEAT_LEVEL).getHeatValue() > 0 && !this.currentRecipes.isEmpty()){
            this.cookingTime++;
            if(this.cookingTime>=100){
                this.processInputs();
                this.currentRecipes.clear();

                level.playSound(
                        null, getBlockPos(),
                        SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.BLOCKS, 1, 1
                );
            }else{
                if(cookingTime%10==0) {
                    level.playSound(
                            null, getBlockPos(),
                            SoundEvents.NOTE_BLOCK_SNARE.value(),
                            SoundSource.BLOCKS, 0.6f, 0.1f+(float) this.cookingTime/100
                    );
                }
            }
        }else{
            this.cookingTime = 0;
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new BlastAlloyForgeMenu(containerId,inventory, this, ContainerLevelAccess.create(level,worldPosition));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        this.cookingTime = tag.getInt("cooking_time");
        this.items.clear();
        ContainerHelper.loadAllItems(tag,this.items,registries);
        ServerHeatNetwork.readNetworkData(this,level,worldPosition,tag);

    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        ServerHeatNetwork.writeNetworkData(this, tag);

        tag.putInt("cooking_time",this.cookingTime);


    }
}
