package asof.heated_constructs.content.machine.saw;

import static asof.heated_constructs.registry.ModBlockEntities.SCARMETAL_SAW_BLOCK_ENTITY;
import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;
import static asof.heated_constructs.registry.ModRecipes.RENDING_RECIPE_TYPE;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.content.machine.component.RecipeProcessor;
import asof.heated_constructs.network.heat.HeatLevel;
import asof.heated_constructs.network.heat.ServerHeatNetwork;
import asof.heated_constructs.recipe.rending.RendingRecipe;
import asof.heated_constructs.content.machine.base.MachineMenu;
import asof.heated_constructs.util.ItemInteractionWrapper;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class ScarmetalSawBlockEntity extends AbstractHeatMachineBlockEntity {
    public static int inputSlot = 0;
    public RecipeProcessor<RendingRecipe, SingleRecipeInput> recipeProcessor =
            new RecipeProcessor<>(
                    RENDING_RECIPE_TYPE.get(),
                    (recipe) -> {},
                    this::recipeFinished,
                    recipe -> 100,
                    this::getInput);

    public ScarmetalSawBlockEntity(
            BlockPos blockPosition,
            BlockState blockState
    ) {
        super(SCARMETAL_SAW_BLOCK_ENTITY.get(), blockPosition, blockState);
        items = NonNullList.withSize(1, ItemStack.EMPTY);
    }

    private static double getRandomInRange(
            RandomSource random,
            double range
    ) {
        return random.nextDouble() * 2 * range - range;
    }

    private SingleRecipeInput getInput() {
        return new SingleRecipeInput(items.get(inputSlot));
    }

    public Vec3 getFlingDirection() {
        Direction direction = this.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return new Vec3(direction.getStepX(), 0, direction.getStepZ());
    }

    public int getSpeedModifier(HeatLevel level) {
        return switch (level) {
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
        recipeProcessor.speed = getSpeedModifier(getBlockState().getValue(HEAT_LEVEL));
        setChanged();
    }

    private void recipeFinished(RendingRecipe recipe) {
        BlockPos blockPosition = getBlockPos();
        ItemStack inputItem = items.get(inputSlot);
        inputItem.shrink(1);
        if (inputItem.getCount() == 0) {
            items.set(inputSlot, ItemStack.EMPTY);
        }

        NonNullList<ItemStack> outputs = recipe.getRandomOutputs();
        Vec3 flingDir = this.getFlingDirection();
        for (ItemStack output : outputs) {
            if (routeOutput(output)) {
                continue;
            }
            double motionX = getRandomInRange(level.random, 0.125) + flingDir.x * 0.5;
            double motionY = getRandomInRange(level.random, 0.125) + 0.2;
            double motionZ = getRandomInRange(level.random, 0.125) + flingDir.z * 0.5;
            ItemEntity itemEntity =
                    new ItemEntity(
                            level,
                            blockPosition.getX() + 0.5 + flingDir.x,
                            blockPosition.getY() + 1,
                            blockPosition.getZ() + 0.5 + flingDir.z,
                            output,
                            motionX,
                            motionY,
                            motionZ);
            level.addFreshEntity(itemEntity);
        }

        level.playSound(
                null,
                blockPosition,
                SoundEvents.UI_STONECUTTER_TAKE_RESULT,
                SoundSource.BLOCKS,
                1,
                (float) (0.95 + Math.random() * 0.1));

        networkCircumstancesChanged();
        updateStuff();
    }

    @Override
    public int getDrain() {
        return this.items.get(inputSlot).getCount() > 0 ? 4 : 1;
    }

    public ItemInteractionResult click(ItemInteractionWrapper event) {
        if (MachineMenu.open(this, event)) {
            return ItemInteractionResult.sidedSuccess(event.level().isClientSide);
        }
        BlockPos blockPosition = event.pos();
        ItemStack item = event.item();

        ItemStack currentInput = this.items.get(inputSlot);
        if (currentInput.isEmpty() && item.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        event.player().swing(event.hand());

        if (!currentInput.isEmpty()) {
            Block.popResourceFromFace(event.level(), blockPosition, Direction.UP, currentInput.copyAndClear());
        }

        this.items.set(inputSlot, item.copyAndClear());

        networkCircumstancesChanged();
        updateStuff();
        return ItemInteractionResult.CONSUME;
    }

    public void tick() {
        if (outputBlocked()) {
            return;
        }
        if (network == null) {
            return;
        }

        RecipeManager manager = level.getRecipeManager();
        ItemStack inputItem = items.get(inputSlot);

        if (!inputItem.isEmpty()) {
            recipeProcessor.tick(manager, level);
        }

        if (level != null
                && level.isClientSide
                && recipeProcessor.isProcessing()
                && !inputItem.isEmpty()) {

            BlockPos blockPosition = getBlockPos();
            Vec3 flingDir = getFlingDirection();
            ItemParticleOption particleOption = new ItemParticleOption(ParticleTypes.ITEM, inputItem);

            int speed = getSpeedModifier(getBlockState().getValue(HEAT_LEVEL));
            int particles = speed * 5;

            for (int l = 0; l < particles; l++) {
                Double recipe = level.random.nextDouble() / 2 + (1 - recipeProcessor.getProgress()) / 2;
                Vec3 particleOffset = flingDir.scale(0.5 - recipe); // r*r will bias towards zero because 0<=r<1

                level.addParticle(
                        particleOption,
                        blockPosition.getX() + 0.5 + particleOffset.x,
                        blockPosition.getY() + 1,
                        blockPosition.getZ() + 0.5 + particleOffset.z,
                        0 + flingDir.x * 0.15 * speed + level.random.nextDouble() * 0.1 - 0.05,
                        level.random.nextDouble() * 0.3 + 0.1,
                        0 + flingDir.z * 0.15 * speed + level.random.nextDouble() * 0.1 - 0.05);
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
        ServerHeatNetwork.readNetworkData(this, level, worldPosition, tag);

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
