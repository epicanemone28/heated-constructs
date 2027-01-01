package asof.heated_constructs.content.machine.generator.coal;

import static asof.heated_constructs.registry.ModBlockEntities.COAL_GENERATOR_BLOCK_ENTITY;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.content.machine.component.RecipeProcessor;
import asof.heated_constructs.network.heat.ServerHeatNetwork;
import asof.heated_constructs.content.machine.base.MachineMenu;
import asof.heated_constructs.util.ItemInteractionWrapper;
import asof.heated_constructs.util.ItemUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class CoalPoweredHeatGeneratorBlockEntity extends AbstractHeatMachineBlockEntity {
    public static int fuelInputSlot = 0;
    public static int cookingSlot = 1;
    // will accept the larger of the two (e.g. if you're using something with a tiny burntime it
    // will let you use more)
    public static int FUEL_CAPACITY_BURNTIME = 400; // 2 coalfuls (32 sticks)
    public static int FUEL_CAPACITY = 4;
    public static int GRILL_CAPACITY = 4;
    public final RecipeProcessor<SmeltingRecipe, SingleRecipeInput> recipeProcessor =
            new RecipeProcessor<>(
                    RecipeType.SMELTING,
                    (recipe) -> {},
                    this::recipeFinished,
                    AbstractCookingRecipe::getCookingTime,
                    this::getRecipeInput);
    public int fuelLevel = 0;

    public CoalPoweredHeatGeneratorBlockEntity(
            BlockPos blockPosition,
            BlockState blockState
    ) {
        super(COAL_GENERATOR_BLOCK_ENTITY.get(), blockPosition, blockState);
        items = NonNullList.withSize(2, ItemStack.EMPTY);
    }

    private SingleRecipeInput getRecipeInput() {
        return new SingleRecipeInput(items.get(cookingSlot));
    }

    @Override
    public int getProduction() {
        return this.fuelLevel > 0 ? 16 : 0;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event) {
        if (MachineMenu.open(this, event)) {
            return ItemInteractionResult.sidedSuccess(event.level().isClientSide);
        }

        BlockPos blockPosition = event.pos();
        ItemStack item = event.item();

        switch (event.hitResult().getDirection()) {
            case UP:
                {
                    RecipeManager manager = event.level().getRecipeManager();
                    SingleRecipeInput input = new SingleRecipeInput(item);

                    boolean canUseItemForRecipe =
                            manager.getRecipeFor(RecipeType.SMELTING, input, event.level())
                                    .isPresent();

                    ItemStack grillItem = this.items.get(cookingSlot);
                    if (canUseItemForRecipe) {
                        if (ItemUtils.TryInsertingItem(items, cookingSlot, item, GRILL_CAPACITY)) {
                            this.updateStuff();
                            return ItemInteractionResult.CONSUME;
                        }
                        return ItemInteractionResult.CONSUME;
                    }

                    if (!grillItem.isEmpty()) {
                        Block.popResourceFromFace(level, blockPosition, Direction.UP, grillItem.copyAndClear());
                        this.updateStuff();
                        return ItemInteractionResult.CONSUME;
                    }

                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
            case DOWN:
                {
                }
            default:
                {
                    int burnTime = item.getBurnTime(null);

                    if (!event.player().isShiftKeyDown() && burnTime > 0) {
                        event.player().swing(event.hand());

                        // if the player is in creative, don't consume fuel item when fueling.
                        if (event.player().getAbilities().instabuild) {
                            item = item.copy();
                        }

                        if (ItemUtils.TryInsertingItem(
                                items,
                                fuelInputSlot,
                                item,
                                Math.max(FUEL_CAPACITY, FUEL_CAPACITY_BURNTIME / burnTime),
                                1)) {

                            int prevFuelAmount = fuelLevel;
                            tryRefueling();
                            if (Math.signum(prevFuelAmount) != Math.signum(fuelLevel)) {
                                level.playSound(
                                        null,
                                        blockPosition,
                                        SoundEvents.FIRECHARGE_USE,
                                        SoundSource.BLOCKS,
                                        1,
                                        (float) (0.95 + Math.random() * 0.1));
                                this.networkCircumstancesChanged();
                            }

                            this.updateStuff();
                        }

                        return ItemInteractionResult.CONSUME;
                    }

                    ItemStack fuelItem = items.get(fuelInputSlot);
                    if (!fuelItem.isEmpty()) {
                        event.player().swing(event.hand());
                        Block.popResourceFromFace(
                                level,
                                blockPosition,
                                event.hitResult().getDirection(),
                                fuelItem.copyAndClear());
                        return ItemInteractionResult.CONSUME;
                    }
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
        }
    }

    private void recipeFinished(SmeltingRecipe recipe) {
        BlockPos blockPosition = getBlockPos();
        ItemStack inputItem = items.get(cookingSlot);
        inputItem.shrink(1);
        if (inputItem.getCount() == 0) {
            items.set(cookingSlot, ItemStack.EMPTY);
        }

        ItemStack result = recipe.assemble(new SingleRecipeInput(inputItem), level.registryAccess());

        if (!routeOutput(result)) {
            ItemEntity itemEntity =
                    new ItemEntity(
                            level,
                            blockPosition.getX() + 0.5,
                            blockPosition.getY() + 1,
                            blockPosition.getZ() + 0.5,
                            result);
            level.addFreshEntity(itemEntity);
        }

        this.updateStuff();
        this.networkCircumstancesChanged();
        // if(this.network != null) this.network.notifyChange(level);
    }

    public void tryRefueling() {
        if (fuelLevel == 0) {
            ItemStack fuelItem = this.items.get(fuelInputSlot);
            int burnTime = fuelItem.getBurnTime(null);

            boolean canBurn = burnTime > 0;

            BlockState state = getBlockState();
            if (state.getValue(BlockStateProperties.LIT) != canBurn) {
                level.setBlockAndUpdate(getBlockPos(), state.setValue(BlockStateProperties.LIT, canBurn));
                this.networkCircumstancesChanged();
            }

            if (canBurn) {
                fuelLevel += burnTime;
                fuelItem.shrink(1);
            } else {
                this.networkCircumstancesChanged();
            }
        }
    }

    public void tick() {
        boolean blocked = outputBlocked();
        BlockPos blockPosition = getBlockPos();
        if (fuelLevel > 0) {
            fuelLevel--;
            tryRefueling();
        }

        if (fuelLevel == 0) {
            return;
        }

        if (getLevel() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    blockPosition.getX() + 0.5,
                    blockPosition.getY() + 1.1,
                    blockPosition.getZ() + 0.5,
                    2,
                    0.25,
                    0,
                    0.25,
                    0);
        }

        RecipeManager manager = level.getRecipeManager();
        ItemStack inputItem = items.get(cookingSlot);

        if (!inputItem.isEmpty()) {
            if (!blocked) {
                recipeProcessor.tick(manager, level);
            }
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

        if (tag.contains("recipeProcessor")) {
            recipeProcessor.fromTag(tag.getCompound("recipeProcessor"));
        }
        this.fuelLevel = tag.getInt("fuelLevel");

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

        tag.put("recipeProcessor", recipeProcessor.toTag());
        tag.putInt("fuelLevel", this.fuelLevel);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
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
