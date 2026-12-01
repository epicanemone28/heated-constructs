package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.blocks.HeatNetwork;
import asof.heated_constructs.blocks.interfaces.HeatNetworkMember;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.recipes.RendingRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

import static asof.heated_constructs.RegisterMisc.SCARMETAL_SAW_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;
import static asof.heated_constructs.recipes.RegisterRecipeStuff.RENDING_RECIPE_TYPE;

public class ScarmetalSawBlockEntity extends BlockEntity implements HeatNetworkMember {
    private static final Logger log = LoggerFactory.getLogger(ScarmetalSawBlockEntity.class);
    HeatNetwork network = null;
    NonNullList<ItemStack> items = NonNullList.withSize(1,ItemStack.EMPTY);

    ResourceLocation currentRecipe;
    int processingTime = 0;

    static int inputSlot = 0;


    public ScarmetalSawBlockEntity(BlockPos pos, BlockState blockState) {
        super(SCARMETAL_SAW_BLOCK_ENTITY.get(), pos, blockState);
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
        return this.items.get(inputSlot).getCount() > 0 ? 4 : 1;
    }

    @Override
    public int getProduction() {
        return 0;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){
        BlockPos pos = event.pos();
        ItemStack item = event.item();


        ItemStack itemStack = this.items.get(inputSlot);
        if(itemStack.isEmpty() && item.isEmpty()){
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        if(!itemStack.isEmpty()){
            ItemEntity itemEntity = new ItemEntity(level,pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,itemStack);
            itemEntity.level();
            level.addFreshEntity(itemEntity);
        }

        this.items.set(inputSlot,item.copyAndClear());

        level.blockEntityChanged(pos);
        level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        if(this.network != null) network.notifyChange(level);
        return ItemInteractionResult.CONSUME;
    }

    private static double getRandomInRange(RandomSource random,double range){
        return random.nextDouble()*2*range-range;
    }

    private void recipeFinished(RendingRecipe recipe){
        BlockPos pos = getBlockPos();
        ItemStack inputItem = items.get(inputSlot);
        inputItem.shrink(1);
        if(inputItem.getCount() == 0) items.set(inputSlot, ItemStack.EMPTY);

        NonNullList<ItemStack> outputs = recipe.getRandomOutputs();
        Vec3 flingDir = this.getFlingDirection();
        for(ItemStack output : outputs){
            double motionX = getRandomInRange(level.random,0.125) + flingDir.x * 0.5;
            double motionY = getRandomInRange(level.random,0.125) + 0.2;
            double motionZ = getRandomInRange(level.random,0.125) + flingDir.z * 0.5;
            ItemEntity itemEntity = new ItemEntity(level,
                    pos.getX()+0.5+flingDir.x,pos.getY()+1,pos.getZ()+0.5+flingDir.z,
                    output,
                    motionX,motionY,motionZ
            );
            level.addFreshEntity(itemEntity);
        }

        level.playSound(null,pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS,1,(float) (0.95+Math.random()*0.1));

        this.setChanged();
        level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        if(this.network != null) network.notifyChange(level);
    }

    public Vec3 getFlingDirection(){
        Direction dir = this.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return new Vec3(dir.getStepX(),0,dir.getStepZ());
    }

    public void tick(){

        if(network == null) return;

        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();

        ItemStack inputItem = items.get(inputSlot);
        SingleRecipeInput input = new SingleRecipeInput(inputItem);
        BlockPos pos = getBlockPos();

        if(!inputItem.isEmpty()){
        }

        if(currentRecipe != null){
            manager.byKey(currentRecipe).ifPresent((recipeHolder)->{
                if(recipeHolder.value() instanceof RendingRecipe recipe){
                    if(recipe.matches(input,level)){

                        processingTime+=switch (getBlockState().getValue(heatLevelProperty)){
                            case UNHEATED -> 0;
                            case HEATED -> 1;
                            case SMOLDERING -> 2;
                            case GLOWING -> 20;
                        };

                        if(processingTime >= 100){
                            processingTime = 0;
                            recipeFinished(recipe);
                        }
                    }else{
                        processingTime = 0;
                    }
                }
            });

        }

        if(!inputItem.isEmpty()){
            if(processingTime == 0 || (currentRecipe == null && processingTime > 0)){

                Optional<RecipeHolder<RendingRecipe>> optionalRecipe =
                        manager.getRecipeFor(RENDING_RECIPE_TYPE.get(), input, level);

                if(optionalRecipe.isEmpty()) {
                    currentRecipe = null;
                    processingTime = 0;
                }else{
                    currentRecipe = optionalRecipe.get().id();
                    processingTime = Math.max(1,processingTime);
                }
            }
        }
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, ScarmetalSawBlockEntity be) {
        be.tick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();

        super.loadAdditional(tag, registries);

        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        HeatNetwork.readNetworkData(level,worldPosition,tag);

        if(tag.contains("current_recipe")){
            this.currentRecipe = ResourceLocation.parse(tag.getString("current_recipe"));
            if(manager.byKey(this.currentRecipe).isEmpty()) this.currentRecipe = null;
        }
        this.processingTime = tag.getInt("processing_time");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        HeatNetwork.writeNetworkData(this,tag);

        if(this.currentRecipe != null){
            tag.putString("current_recipe",this.currentRecipe.toString());
        }
        tag.putInt("processing_time",this.processingTime);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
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
