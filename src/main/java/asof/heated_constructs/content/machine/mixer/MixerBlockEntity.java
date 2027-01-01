package asof.heated_constructs.content.machine.mixer;

import static asof.heated_constructs.registry.ModBlockEntities.MIXER_BLOCK_ENTITY;
import static asof.heated_constructs.registry.ModRecipes.MIXING_RECIPE_TYPE;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.content.machine.component.RecipeProcessor;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeInput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutput;
import asof.heated_constructs.network.fluid.graph.node.PipeNodeOutputListening;
import asof.heated_constructs.network.heat.ServerHeatNetwork;
import asof.heated_constructs.recipe.mixing.DampRecipeInput;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.content.machine.base.MachineMenu;
import asof.heated_constructs.util.ItemInteractionWrapper;
import asof.heated_constructs.util.ItemUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class MixerBlockEntity extends AbstractHeatMachineBlockEntity {

    public Fluid currentFluid = Fluids.EMPTY;
    public Fluid targetFluid = Fluids.EMPTY;
    public int filledAmount = 0;

    public PipeNodeOutput fluidInput;
    public PipeNodeInput fluidOutput;
    public RecipeProcessor<MixingRecipe, DampRecipeInput> recipeProcessor =
            new RecipeProcessor<>(
                    MIXING_RECIPE_TYPE.get(),
                    this::recipeChanged,
                    this::recipeFinished,
                    MixingRecipe::getDuration,
                    this::getInput);

    public MixerBlockEntity(
            BlockPos blockPosition,
            BlockState blockState
    ) {
        super(MIXER_BLOCK_ENTITY.get(), blockPosition, blockState);
        items = NonNullList.withSize(9, ItemStack.EMPTY);

        fluidInput =
                new PipeNodeOutputListening(
                        blockPosition, level, this::fluidChanged, (flowRate) -> {});
        fluidOutput = new PipeNodeInput(blockPosition, level, Fluids.EMPTY, 0);
    }

    private void fluidChanged(Fluid fluid) {
        this.targetFluid = fluid;
        this.updateStuff();
    }

    private DampRecipeInput getInput() {
        return new DampRecipeInput(this.items, this.currentFluid);
    }

    private void recipeChanged(@Nullable MixingRecipe recipe) {
        if (recipe == null) {
            fluidOutput.setFluidAndNotify(Fluids.EMPTY, 0);
        } else {
            fluidOutput.setFluidAndNotify(recipe.getOutputFluid(), 50);
        }
        this.updateStuff();
    }

    private void recipeFinished(MixingRecipe recipe) {
        BlockPos blockPosition = getBlockPos();

        if (!recipe.consume(getInput())) {
            return;
        }

        for (ItemStack output : recipe.getRandomOutputs()) {
            if (routeOutput(output)) {
                continue;
            }
            Block.popResourceFromFace(
                    level,
                    blockPosition,
                    getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING),
                    output);
        }

        level.playSound(
                null,
                blockPosition,
                SoundEvents.BREWING_STAND_BREW,
                SoundSource.BLOCKS,
                1,
                (float) (0.95 + Math.random() * 0.1));

        updateStuff();
    }

    public ItemInteractionResult click(ItemInteractionWrapper event) {
        if (MachineMenu.open(this, event)) {
            return ItemInteractionResult.sidedSuccess(event.level().isClientSide);
        }
        BlockPos blockPosition = event.pos();
        ItemStack item = event.item();

        Integer slot = null;

        if (!item.isEmpty()) {
            for (int i = 0; i < this.items.size(); i++) {
                ItemStack itemAt = this.items.get(i);
                if (ItemStack.isSameItemSameComponents(itemAt, item) && itemAt.getCount() < 16) {
                    slot = i;
                    break;
                }
            }
            if (slot == null) {
                for (int i = 0; i < this.items.size(); i++) {
                    ItemStack itemAt = this.items.get(i);
                    if (itemAt.isEmpty()) {
                        slot = i;
                        break;
                    }
                }
            }
        }

        if (slot != null) {
            ItemUtils.TryInsertingItem(this.items, slot, item, 16);
        } else {

            for (int i = this.items.size() - 1; i >= 0; i--) {
                ItemStack itemAt = this.items.get(i);
                if (!itemAt.isEmpty()) {
                    slot = i;
                    Block.popResourceFromFace(event.level(), blockPosition, Direction.UP, itemAt.copyAndClear());
                    break;
                }
            }
        }

        if (slot == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        updateStuff();
        return ItemInteractionResult.CONSUME;
    }

    public void tick() {
        if (outputBlocked()) {
            return;
        }

        if (currentFluid != targetFluid) {
            if (filledAmount > 0) {
                filledAmount--;
            } else {
                currentFluid = targetFluid;
            }
        } else if (filledAmount < 20 && currentFluid != Fluids.EMPTY) {
            filledAmount++;
        } else {
            RecipeManager manager = level.getRecipeManager();
            recipeProcessor.tick(manager, level);
        }
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(tag, registries);

        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        ServerHeatNetwork.readNetworkData(this, level, worldPosition, tag);

        if (tag.contains("fluid")) {
            this.targetFluid =
                    BuiltInRegistries.FLUID
                            .byNameCodec()
                            .parse(NbtOps.INSTANCE, tag.get("fluid"))
                            .result()
                            .orElse(Fluids.EMPTY);
        }
        if (tag.contains("recipeProcessor")) {
            recipeProcessor.fromTag(tag.getCompound("recipeProcessor"));
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(tag, registries);
        tag.put("fluid", BuiltInRegistries.FLUID.byNameCodec().encodeStart(NbtOps.INSTANCE, targetFluid).getOrThrow());
        ContainerHelper.saveAllItems(tag, this.items, registries);
        ServerHeatNetwork.writeNetworkData(this, tag);

        tag.put("recipeProcessor", recipeProcessor.toTag());
    }

    // Create an update tag here, like above.
    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(
            CompoundTag tag,
            HolderLookup.Provider lookupProvider
    ) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
