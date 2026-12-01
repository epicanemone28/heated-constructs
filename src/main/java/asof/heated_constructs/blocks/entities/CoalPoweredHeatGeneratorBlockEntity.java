package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.components.RecipeProcessor;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.helpers.ItemUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Optional;

import static asof.heated_constructs.RegisterMisc.COAL_GENERATOR_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class CoalPoweredHeatGeneratorBlockEntity extends BlockEntity implements HeatNetworkMember {
    HeatNetwork network = null;
    public int fuelLevel = 0;

    public final RecipeProcessor<SmeltingRecipe,SingleRecipeInput> recipeProcessor = new RecipeProcessor<>(
            RecipeType.SMELTING,
            this::recipeFinished,
            AbstractCookingRecipe::getCookingTime,
            this::getRecipeInput
    );

    private SingleRecipeInput getRecipeInput() {
        return new SingleRecipeInput(items.get(cookingSlot));
    }

    NonNullList<ItemStack> items = NonNullList.withSize(2,ItemStack.EMPTY);

    static int fuelInputSlot = 0;
    static int cookingSlot = 1;

    // will accept the larger of the two (e.g. if you're using something with a tiny burntime it will let you use more)
    public static int FUEL_CAPACITY_BURNTIME = 400; // 2 coalfuls (32 sticks)
    public static int FUEL_CAPACITY = 4;

    public static int GRILL_CAPACITY = 4;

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
                if(canUseItemForRecipe){
                    if(ItemUtils.TryInsertingItem(items,cookingSlot,item,GRILL_CAPACITY)){
                        level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
                        return ItemInteractionResult.CONSUME;
                    }
                    return ItemInteractionResult.CONSUME;
                }

                if(!grillItem.isEmpty()){
                    Block.popResourceFromFace(level,pos, Direction.UP,grillItem.copyAndClear());
                    level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
                    return ItemInteractionResult.CONSUME;
                }

                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            case DOWN: {}
            default: {
                int burnTime = item.getBurnTime(null);

                if(!event.player().isShiftKeyDown() && burnTime>0){
                    event.player().swing(event.hand());
                    if(ItemUtils.TryInsertingItem(items,fuelInputSlot,item,Math.max(FUEL_CAPACITY,FUEL_CAPACITY_BURNTIME/burnTime),1)){

                        int prevFuelAmount = fuelLevel;
                        tryRefueling();
                        if(Math.signum(prevFuelAmount) != Math.signum(fuelLevel)){
                            level.playSound(null,pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS,1,(float) (0.95+Math.random()*0.1));
                            if(network != null) network.notifyChange(level);
                        }

                        level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
                    }

                    return ItemInteractionResult.CONSUME;
                }

                ItemStack fuelItem = items.get(fuelInputSlot);
                if(!fuelItem.isEmpty()){
                    event.player().swing(event.hand());
                    Block.popResourceFromFace(level, pos, event.hitResult().getDirection(), fuelItem.copyAndClear());
                    return ItemInteractionResult.CONSUME;
                }
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }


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
        if(this.network != null) this.network.notifyChange(level);
    }

    public void tryRefueling(){
        if (fuelLevel == 0) {
            ItemStack fuelItem = this.items.get(fuelInputSlot);
            int burnTime = fuelItem.getBurnTime(null);

            boolean canBurn = burnTime > 0;

            BlockState state = getBlockState();
            if(state.getValue(BlockStateProperties.LIT) != canBurn){
                level.setBlockAndUpdate(getBlockPos(),state.setValue(BlockStateProperties.LIT,canBurn));
            }

            if(canBurn){
                fuelLevel += burnTime;
                fuelItem.shrink(1);
            }else{
                if(network != null) network.notifyChange(level);
            }
        }
    }

    public void tick(){
        BlockPos pos = getBlockPos();
        if(fuelLevel>0){
            fuelLevel--;
            tryRefueling();
        }

        if(fuelLevel == 0) return;

        if(getLevel() instanceof ServerLevel serverLevel){
            serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    pos.getX()+0.5,pos.getY()+1.1,pos.getZ()+0.5,
                    2,0.25,0,0.25,0
            );
        }

        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();
        ItemStack inputItem = items.get(cookingSlot);

        if(!inputItem.isEmpty()) recipeProcessor.tick(manager,level);
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, CoalPoweredHeatGeneratorBlockEntity coalGen) {
        coalGen.tick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);

        if(tag.contains("recipeProcessor")) recipeProcessor.fromTag(tag.getCompound("recipeProcessor"));
        this.fuelLevel = tag.getInt("fuelLevel");

        HeatNetwork.readNetworkData(level,worldPosition, tag);

    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        HeatNetwork.writeNetworkData(this, tag);

        tag.put("recipeProcessor",recipeProcessor.toTag());
        tag.putInt("fuelLevel",this.fuelLevel);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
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
