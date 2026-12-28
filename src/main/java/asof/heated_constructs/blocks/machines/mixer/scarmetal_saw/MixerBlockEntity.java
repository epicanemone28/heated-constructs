package asof.heated_constructs.blocks.machines.mixer.scarmetal_saw;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.blocks.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.blocks.components.RecipeProcessor;
import asof.heated_constructs.fluid_network.FluidNetwork;
import asof.heated_constructs.fluid_network.FluidNetworkTarget;
import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import asof.heated_constructs.fluid_network.graph.PipeNodeInput;
import asof.heated_constructs.fluid_network.graph.PipeNodeOutput;
import asof.heated_constructs.fluid_network.graph.PipeNodeOutputListening;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.helpers.ItemUtils;
import asof.heated_constructs.helpers.LevelBlockFace;
import asof.heated_constructs.recipes.mixing_recipe.DampRecipeInput;
import asof.heated_constructs.recipes.mixing_recipe.MixingRecipe;
import asof.heated_constructs.recipes.rending.RendingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterBlockEntities.MIXER_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;
import static asof.heated_constructs.recipes.RegisterRecipeStuff.MIXING_RECIPE_TYPE;
import static asof.heated_constructs.recipes.RegisterRecipeStuff.RENDING_RECIPE_TYPE;

@ParametersAreNonnullByDefault
public class MixerBlockEntity extends AbstractHeatMachineBlockEntity {

    public Fluid currentFluid = Fluids.EMPTY;
    public Fluid targetFluid = Fluids.EMPTY;
    public int filledAmount = 0;

    public PipeNodeOutput fluidInput;
    public PipeNodeInput fluidOutput;

    public MixerBlockEntity(BlockPos pos, BlockState blockState) {
        super(MIXER_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(9,ItemStack.EMPTY);

        fluidInput = new PipeNodeOutputListening(pos,level,this::fluidChanged,(a)->{});
        fluidOutput = new PipeNodeInput(pos,level,Fluids.EMPTY,0);
    }

    private void fluidChanged(Fluid fluid) {
        this.targetFluid = fluid;
        this.updateStuff();
    }

    public RecipeProcessor<MixingRecipe, DampRecipeInput> recipeProcessor = new RecipeProcessor<>(
            MIXING_RECIPE_TYPE.get(),
            this::recipeChanged,
            this::recipeFinished,
            MixingRecipe::getDuration,
            this::getInput
    );

    private DampRecipeInput getInput(){
        return new DampRecipeInput(
            this.items,
            this.currentFluid
        );
    }


    private void recipeChanged(@Nullable MixingRecipe recipe) {
        if(recipe == null){
            fluidOutput.setFluidAndNotify(Fluids.EMPTY,0);
        }else{
            fluidOutput.setFluidAndNotify(recipe.getOutputFluid(),50);
        }
        this.updateStuff();
    }

    private void recipeFinished(MixingRecipe recipe) {
        BlockPos pos = getBlockPos();

        for(SizedIngredient ingredient : recipe.getSizedIngredients()){
            int count = ingredient.count();
            for (ItemStack item : this.items) {
                if(ingredient.test(item)){
                    int consumed = Math.min(count,item.getCount());
                    count -= consumed;
                    item.shrink(consumed);
                }
                if(count == 0) break;
            }
            if(count > 0) throw new RuntimeException("recipe finished with insufficient ingredients??");
        }

        for (ItemStack output : recipe.getRandomOutputs()) {
            Block.popResourceFromFace(level,pos,getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING),output);
        }

        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, (float) (0.95 + Math.random() * 0.1));

        updateStuff();
    }

    public ItemInteractionResult click(ItemInteractionWrapper event){
        BlockPos pos = event.pos();
        ItemStack item = event.item();

        Integer slot = null;

        if(!item.isEmpty()){
            for (int i = 0; i < this.items.size(); i++) {
                ItemStack itemAt = this.items.get(i);
                if(ItemStack.isSameItemSameComponents(itemAt, item) && itemAt.getCount() < 16){
                    slot = i;
                    break;
                }
            }
            if(slot == null) for (int i = 0; i < this.items.size(); i++) {
                ItemStack itemAt = this.items.get(i);
                if(itemAt.isEmpty()){
                    slot = i;
                    break;
                }
            }
        }

        if(slot != null){
            ItemUtils.TryInsertingItem(this.items,slot,item,16);
        }else{

            for (int i = this.items.size()-1; i >= 0; i--) {
                ItemStack itemAt = this.items.get(i);
                if(!itemAt.isEmpty()){
                    slot = i;
                    Block.popResourceFromFace(event.level(),pos,Direction.UP,itemAt.copyAndClear());
                    break;
                }
            }
        }

        if(slot == null){
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        updateStuff();
        return ItemInteractionResult.CONSUME;
    }

    public void tick(){

        if(currentFluid != targetFluid){
            if(filledAmount>0){
                filledAmount--;
            }else{
                currentFluid = targetFluid;
            }
        }else if(filledAmount < 20 && currentFluid != Fluids.EMPTY){
            filledAmount++;
        }else{
            RecipeManager manager = level.getRecipeManager();
            recipeProcessor.tick(manager,level);
        }


        if(level != null && level.isClientSide && recipeProcessor.isProcessing()){

        }
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, MixerBlockEntity be) {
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

        if(tag.contains("fluid")){
            this.targetFluid = BuiltInRegistries.FLUID.byNameCodec().parse(NbtOps.INSTANCE, tag.get("fluid")).getOrThrow();
        }
        if(tag.contains("recipeProcessor")) recipeProcessor.fromTag(tag.getCompound("recipeProcessor"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("fluid",BuiltInRegistries.FLUID.byNameCodec().encodeStart(NbtOps.INSTANCE, targetFluid).getOrThrow());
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
