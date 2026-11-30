package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SmokeParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

import static asof.heated_constructs.RegisterMisc.COAL_GENERATOR_BLOCK_ENTITY;

public class CoalPoweredHeatGeneratorBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;
    public int fuelLevel = 0;
    public int cookingTime = 0;
    private ResourceLocation currentRecipe;

    NonNullList<ItemStack> items = NonNullList.withSize(2,ItemStack.EMPTY);

    static int inputSlot = 0;
    static int cookingSlot = 1;

    public CoalPoweredHeatGeneratorBlockEntity(BlockPos pos, BlockState blockState) {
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
        return this.fuelLevel > 0 ? 16 : 0;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){

        BlockPos pos = event.pos();
        ItemStack item = event.item();


        switch(event.hitResult().getDirection()){
            case UP: {
                RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();
                SingleRecipeInput input = new SingleRecipeInput(item);
                boolean canUseItemForRecipe = !manager.getRecipeFor(RecipeType.SMELTING,input,event.level()).isEmpty();

                ItemStack grillItem = this.items.get(cookingSlot);

                if(ItemStack.isSameItemSameComponents(grillItem,item)){
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }

                if(!grillItem.isEmpty()){
                    ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,grillItem.copyAndClear());
                    level.addFreshEntity(itemEntity);
                }
                if(!canUseItemForRecipe){
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }

                this.items.set(cookingSlot,item.copyAndClear());

                level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
                return ItemInteractionResult.CONSUME;
            }
            case DOWN: {}
            case null, default: {
                int burnTime = item.getBurnTime(null);

                if(burnTime>0){
                    event.player().swing(event.hand());
                    if(this.fuelLevel > 1000 || this.network == null){
                        return ItemInteractionResult.CONSUME;
                    }
                    item.shrink(1);
                    int prevFuelAmount = fuelLevel;
                    fuelLevel += burnTime;
                    if(Math.signum(prevFuelAmount) != Math.signum(fuelLevel)) this.network.notifyChange(level);

                    level.playSound(null,pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS,1,(float) (0.95+Math.random()*0.1));
                    level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
                    return ItemInteractionResult.CONSUME;
                }
            }
        }


        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private void recipeFinished(SmeltingRecipe recipe){
        BlockPos pos = getBlockPos();
        ItemStack inputItem = items.get(cookingSlot);
        inputItem.shrink(1);
        if(inputItem.getCount() == 0) items.set(cookingSlot, ItemStack.EMPTY);

        ItemStack result = recipe.assemble(new SingleRecipeInput(inputItem),level.registryAccess());

        ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,result);
        level.addFreshEntity(itemEntity);

        this.setChanged();
        level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public void tick(){
        BlockPos pos = getBlockPos();
        if(network == null) return;
        if(getLevel() instanceof ServerLevel serverLevel){
            if(this.fuelLevel > 0){
                serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    pos.getX()+0.5,pos.getY()+1.1,pos.getZ()+0.5,
                    2,0.25,0,0.25,0
                );
            }
        }

        if(fuelLevel>0) {
            fuelLevel--;
            if (fuelLevel == 0) {
                network.notifyChange(level);
            }
        }else{
            return;
        }

        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();

        ItemStack inputItem = items.get(cookingSlot);
        SingleRecipeInput input = new SingleRecipeInput(inputItem);

        if(currentRecipe != null){
            manager.byKey(currentRecipe).ifPresent((recipeHolder)->{
                if(recipeHolder.value() instanceof SmeltingRecipe recipe){
                    if(recipe.matches(input,level)){
                        cookingTime++;
                        if(cookingTime >= 200){
                            cookingTime = 0;
                            recipeFinished(recipe);
                        }
                    }else{
                        cookingTime = 0;
                    }
                }
            });

        }

        if(!inputItem.isEmpty()){
            if(cookingTime == 0 || currentRecipe == null && cookingTime > 0){

                Optional<RecipeHolder<SmeltingRecipe>> optionalRecipe =
                        manager.getRecipeFor(RecipeType.SMELTING, input,level);

                if(optionalRecipe.isEmpty()) {
                    currentRecipe = null;
                    cookingTime = 0;
                }else{
                    currentRecipe = optionalRecipe.get().id();
                    cookingTime = Math.max(1,cookingTime);
                }
            }
        }
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, CoalPoweredHeatGeneratorBlockEntity coalGen) {
        coalGen.tick();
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
        this.fuelLevel = tag.getInt("fuel_level");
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
        tag.putInt("fuel_level",this.fuelLevel);
        tag.putInt("cooking_time",this.cookingTime);


    }
}
