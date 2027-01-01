package asof.heated_constructs.content.machine.saw;

import static asof.heated_constructs.registry.ModBlockEntities.SCARMETAL_SAW_BLOCK_ENTITY;
import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.network.heat.connection.HeatConductingBlock;
import asof.heated_constructs.util.ItemInteractionWrapper;
import asof.heated_constructs.util.Utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class ScarmetalSawBlock extends Block implements HeatConductingBlock, EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ScarmetalSawBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HEAT_LEVEL);
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        state = state.setValue(FACING, context.getHorizontalDirection());
        return state;
    }

    @Override
    protected @NotNull VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos blockPosition,
            CollisionContext context
    ) {
        return box(0, 0, 0, 16, 13, 16);
    }

    @Override
    public boolean faceConductive(
            BlockState state,
            Direction direction
    ) {
        return direction != Direction.UP;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(
            BlockPos blockPos,
            BlockState blockState
    ) {
        return new ScarmetalSawBlockEntity(blockPos, blockState);
    }

    @Override
    protected void onRemove(
            BlockState state,
            Level level,
            BlockPos blockPosition,
            BlockState newState,
            boolean movedByPiston
    ) {
        AbstractHeatMachineBlockEntity.dropMachineContents(state, newState, level, blockPosition);
        super.onRemove(state, level, blockPosition, newState, movedByPiston);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> type
    ) {
        return Utils.createTickerHelper(type, SCARMETAL_SAW_BLOCK_ENTITY.get(), ScarmetalSawBlockEntity::tick);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            ItemStack item,
            BlockState state,
            Level level,
            BlockPos blockPosition,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        ItemInteractionWrapper wrapper =
                new ItemInteractionWrapper(
                        item, state, level, blockPosition, player, hand, hitResult);

        if (level.getBlockEntity(blockPosition) instanceof ScarmetalSawBlockEntity blockEntity) {
            ItemInteractionResult result = blockEntity.click(wrapper);
            if (result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
                return super.useItemOn(item, state, level, blockPosition, player, hand, hitResult);
            } else {
                return result;
            }
        }

        return super.useItemOn(item, state, level, blockPosition, player, hand, hitResult);
    }
}
