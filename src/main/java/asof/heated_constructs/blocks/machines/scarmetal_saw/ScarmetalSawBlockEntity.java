package asof.heated_constructs.blocks.machines.scarmetal_saw;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.blocks.components.RecipeProcessor;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.recipes.rending.RendingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterBlockEntities.SCARMETAL_SAW_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;
import static asof.heated_constructs.recipes.RegisterRecipeStuff.RENDING_RECIPE_TYPE;

@ParametersAreNonnullByDefault
public class ScarmetalSawBlockEntity extends AbstractHeatMachineBlockEntity {
    public static int inputSlot = 0;

    public ScarmetalSawBlockEntity(BlockPos pos, BlockState blockState) {
        super(SCARMETAL_SAW_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(1,ItemStack.EMPTY);
    }

    public RecipeProcessor<RendingRecipe,SingleRecipeInput> recipeProcessor = new RecipeProcessor<>(
            RENDING_RECIPE_TYPE.get(),
            (r)->{},
            this::recipeFinished,
            r->100,
            this::getInput
    );

    private SingleRecipeInput getInput(){
        return new SingleRecipeInput(items.get(inputSlot));
    }

    public Vec3 getFlingDirection(){
        Direction dir = this.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return new Vec3(dir.getStepX(),0,dir.getStepZ());
    }
    private static double getRandomInRange(RandomSource random,double range){
        return random.nextDouble()*2*range-range;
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
        recipeProcessor.speed = getSpeedModifier(getBlockState().getValue(heatLevelProperty));
        setChanged();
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

        networkCircumstancesChanged();
        updateStuff();
    }

    @Override
    public int getDrain() {
        return this.items.get(inputSlot).getCount() > 0 ? 4 : 1;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){
        BlockPos pos = event.pos();
        ItemStack item = event.item();


        ItemStack currentInput = this.items.get(inputSlot);
        if(currentInput.isEmpty() && item.isEmpty()){
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        if(!currentInput.isEmpty()){
            Block.popResourceFromFace(event.level(),pos,Direction.UP,currentInput.copyAndClear());
        }

        this.items.set(inputSlot,item.copyAndClear());

        networkCircumstancesChanged();
        updateStuff();
        return ItemInteractionResult.CONSUME;
    }


    public void tick(){
        if(network == null) return;

        RecipeManager manager = level.getRecipeManager();
        ItemStack inputItem = items.get(inputSlot);

        if(!inputItem.isEmpty()){
            recipeProcessor.tick(manager,level);
        }

        if(level != null && level.isClientSide && recipeProcessor.isProcessing() && !inputItem.isEmpty()){

            BlockPos pos = getBlockPos();
            Vec3 flingDir = getFlingDirection();
            ItemParticleOption particleOption = new ItemParticleOption(ParticleTypes.ITEM,inputItem);


            int speed = getSpeedModifier(getBlockState().getValue(heatLevelProperty));
            int particles = speed * 5;

            for(int l = 0; l < particles; l++){
                Double r = level.random.nextDouble()/2 + (1-recipeProcessor.getProgress())/2;
                Vec3 particleOffset = flingDir.scale(0.5-r); // r*r will bias towards zero because 0<=r<1

                level.addParticle(particleOption,
                        pos.getX()+0.5+particleOffset.x,pos.getY()+1,pos.getZ()+0.5+particleOffset.z,
                        0 + flingDir.x*0.15*speed + level.random.nextDouble()*0.1-0.05,
                        level.random.nextDouble()*0.3+0.1,
                        0 + flingDir.z*0.15*speed + level.random.nextDouble()*0.1-0.05
                );
            }
        }
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, ScarmetalSawBlockEntity be) {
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

        if(tag.contains("recipeProcessor")) recipeProcessor.fromTag(tag.getCompound("recipeProcessor"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        ServerHeatNetwork.writeNetworkData(this,tag);

        tag.put("recipeProcessor",recipeProcessor.toTag());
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
