package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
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

    NonNullList<ItemStack> items = NonNullList.withSize(4,ItemStack.EMPTY);

    int inputSlot = 0;
    int cookingSlot = 1;
    int[] outputSlots = new int[]{2,3};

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

    public ItemInteractionResult click(Level level, BlockPos pos, ItemStack item, Player player, Direction face){

        switch(face){
            case UP: {
                ItemStack itemStack = this.items.get(inputSlot);

                if(ItemStack.isSameItemSameComponents(itemStack, item)){
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }

                if(!itemStack.isEmpty()){
                    ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,itemStack);
                    level.addFreshEntity(itemEntity);
                }

                this.items.set(inputSlot,item.copyAndClear());
                level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);

                return ItemInteractionResult.CONSUME;
            }
            case DOWN: {}
            case null, default: {
                int burnTime = item.getBurnTime(null);

                if(burnTime>0 && this.fuelLevel < 1000 && this.network != null){
                    int prevFuelAmount = fuelLevel;
                    fuelLevel += burnTime;
                    if(Math.signum(prevFuelAmount) != Math.signum(fuelLevel)) this.network.notifyChange(level);
                    return ItemInteractionResult.CONSUME;
                }
            }
        }


        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private void recipeFinished(SmeltingRecipe recipe){
        BlockPos pos = getBlockPos();
        ItemStack inputItem = items.get(inputSlot);
        inputItem.shrink(1);
        if(inputItem.getCount() == 0) items.set(inputSlot, ItemStack.EMPTY);

        ItemStack result = recipe.assemble(new SingleRecipeInput(inputItem),level.registryAccess());

        ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,result);
        level.addFreshEntity(itemEntity);

        level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public void tick(){
        if(network == null) return;

        if(fuelLevel>0) {
            fuelLevel--;
            if (fuelLevel == 0) {
                network.notifyChange(level);
            }
        }else{
            return;
        }

        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();

        ItemStack inputItem = items.get(inputSlot);
        SingleRecipeInput input = new SingleRecipeInput(inputItem);

        if(currentRecipe != null){
            manager.byKey(currentRecipe).ifPresent((recipeHolder)->{
                if(recipeHolder.value() instanceof SmeltingRecipe recipe){
                    if(recipe.matches(input,level)){
                        BlockPos pos = getBlockPos();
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
