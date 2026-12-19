package asof.heated_constructs.blocks.machines.blast_alloy_forge;

import asof.heated_constructs.heat_network.HeatConductingBlock;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterIndustryBlocks.BLAST_ALLOY_FORGE_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;

@ParametersAreNonnullByDefault
public class BlastAlloyForgeBlock extends Block implements HeatConductingBlock, EntityBlock {

    public BlastAlloyForgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(heatLevelProperty);
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
        builder.add(BlockStateProperties.OPEN);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite());
        state = state.setValue(BlockStateProperties.OPEN,false);
        return state;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(0,0,0,16,16,16);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new BlastAlloyForgeBlockEntity(blockPos,blockState);
    }

    // We use a second method here due to generic conversions
    // If extending `BaseEntityBlock`, this method is also available there as a protected static method
    private static <E extends BlockEntity, A extends BlockEntity> @Nullable BlockEntityTicker<A> createTickerHelper(
            BlockEntityType<A> type, BlockEntityType<E> checkedType, BlockEntityTicker<? super E> ticker
    ) {
        return checkedType == type ? (BlockEntityTicker<A>) ticker : null;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean p_60519_) {
        super.onRemove(state, level, pos, newState, p_60519_);
        Containers.dropContentsOnDestroy(state,newState,level,pos);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        // You can return different tickers here, depending on whatever factors you want. A common use case would be
        // to return different tickers on the client or server, only tick one side to begin with,
        // or only return a ticker for some blockstates (e.g. when using a "my machine is working" blockstate property).
        return createTickerHelper(type, BLAST_ALLOY_FORGE_BLOCK_ENTITY.get(), BlastAlloyForgeBlockEntity::staticTick);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemInteractionWrapper wrapper = new ItemInteractionWrapper(item, state, level, pos, player, hand, hitResult);

        if(level.getBlockEntity(pos) instanceof BlastAlloyForgeBlockEntity be) {
            ItemInteractionResult result = be.click(wrapper);
            if(result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION){
                return super.useItemOn(item,state,level,pos,player,hand,hitResult);
            }else{
                return result;
            }
        }

        return super.useItemOn(item,state,level,pos,player,hand,hitResult);
    }

    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id,inv,player)->{
            BlockEntity be = level.getBlockEntity(pos);
            if(be instanceof BlastAlloyForgeBlockEntity blockEntity){
                return blockEntity.createMenu(id,inv);
            }
            throw new RuntimeException("huh? didn't get any/the correct block entity");
        }, Component.translatable("bluhbluh"));
    }
}
