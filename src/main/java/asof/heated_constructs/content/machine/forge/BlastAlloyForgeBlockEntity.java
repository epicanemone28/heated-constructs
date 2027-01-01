package asof.heated_constructs.content.machine.forge;

import static asof.heated_constructs.registry.ModBlockEntities.BLAST_ALLOY_FORGE_BLOCK_ENTITY;
import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.network.heat.ServerHeatNetwork;
import asof.heated_constructs.network.heat.connection.HeatNetworkMember;
import asof.heated_constructs.recipe.forging.ForgeRecipeMatch;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.forging.RatioedRecipeInput;
import asof.heated_constructs.util.ItemInteractionWrapper;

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

public class BlastAlloyForgeBlockEntity extends AbstractHeatMachineBlockEntity
        implements HeatNetworkMember, IItemHandler {

    public static BooleanProperty OPEN = BlockStateProperties.OPEN;
    public List<ForgeRecipeMatch> currentRecipes = new ArrayList<>();
    public int cookingTime = 0;

    public BlastAlloyForgeBlockEntity(
            BlockPos blockPosition,
            BlockState blockState
    ) {
        super(BLAST_ALLOY_FORGE_BLOCK_ENTITY.get(), blockPosition, blockState);
        items = NonNullList.withSize(9, ItemStack.EMPTY);
    }

    public RatioedRecipeInput getInput() {
        return new RatioedRecipeInput(this.items);
    }

    public void recipeChanged(ForgingRecipe recipe) {}

    public void recipeFinished(ForgingRecipe recipe) {}

    @Override
    public int getDrain() {
        return 16;
    }

    void processInputs() {
        List<ForgeRecipeMatch> matches = ForgeRecipeMatch.getAllRecipes(level.getRecipeManager(), level, items);

        for (ForgeRecipeMatch match : matches) {
            List<ItemStack> inputItems = match.slots.stream().map(slotIndex -> this.items.get(slotIndex)).toList();
            List<ItemStack> stacks = match.recipe.process(inputItems);
            for (int i = 0; i < match.slots.size(); i++) {
                ItemStack result = stacks.get(i);
                this.items.set(match.slots.get(i), routeOutput(result) ? ItemStack.EMPTY : result);
            }
        }
    }

    public boolean doorClosed() {
        return !getBlockState().getValue(OPEN);
    }

    public ItemInteractionResult click(ItemInteractionWrapper event) {
        BlockPos blockPosition = event.pos();
        BlockState state = getBlockState();
        Player player = event.player();

        boolean open = state.getValue(OPEN);

        Direction face = event.hitResult().getDirection();
        if (event.player().isShiftKeyDown() && event.hand() != InteractionHand.OFF_HAND) {

            if (open) {
                currentRecipes = ForgeRecipeMatch.getAllRecipes(level.getRecipeManager(), level, items);
            } else {
                currentRecipes.clear();
            }

            level.playSound(
                    null,
                    blockPosition,
                    open ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN,
                    SoundSource.BLOCKS,
                    1,
                    1);

            level.setBlock(blockPosition, state.setValue(OPEN, !open), Block.UPDATE_ALL);
            return ItemInteractionResult.CONSUME;
        } else {
            if (face == state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                if (open) {
                    event.player().openMenu(state.getMenuProvider(level, blockPosition));
                } else {
                    player.displayClientMessage(
                            Component.translatable(
                                    "heated_constructs.message.blast_alloy_forge.menu_inaccessible_hatch"),
                            true);
                }
            }
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public void tick() {
        if (outputBlocked()) {
            return;
        }
        if (doorClosed()
                && getBlockState().getValue(HEAT_LEVEL).getHeatValue() > 0
                && !this.currentRecipes.isEmpty()) {
            this.cookingTime++;
            if (this.cookingTime >= 100) {
                if (!level.isClientSide) {
                    this.processInputs();
                    updateStuff();
                }
                this.currentRecipes.clear();

                level.playSound(null, getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1, 1);
            } else {
                if (cookingTime % 10 == 0) {
                    level.playSound(
                            null,
                            getBlockPos(),
                            SoundEvents.NOTE_BLOCK_SNARE.value(),
                            SoundSource.BLOCKS,
                            0.6f,
                            0.1f + (float) this.cookingTime / 100);
                }
            }
        } else {
            this.cookingTime = 0;
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(
            int containerId,
            Inventory inventory
    ) {
        return new BlastAlloyForgeMenu(containerId, inventory, this, ContainerLevelAccess.create(level, worldPosition));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(tag, registries);
        this.cookingTime = tag.getInt("cooking_time");
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        ServerHeatNetwork.readNetworkData(this, level, worldPosition, tag);
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        ServerHeatNetwork.writeNetworkData(this, tag);

        tag.putInt("cooking_time", this.cookingTime);
    }
}
