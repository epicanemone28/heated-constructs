package asof.heated_constructs.blocks.machines.coal_generator;

import asof.heated_constructs.heat_network.HeatConductingBlock;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterIndustryBlocks.COAL_GENERATOR_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class CoalPoweredHeatGeneratorBlock extends Block implements HeatConductingBlock, EntityBlock {


    public CoalPoweredHeatGeneratorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(
                getStateDefinition().any().setValue(BlockStateProperties.LIT,false)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.LIT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new CoalPoweredHeatGeneratorBlockEntity(blockPos,blockState);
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
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level _level, BlockState _state, BlockEntityType<T> type) {
        // You can return different tickers here, depending on whatever factors you want. A common use case would be
        // to return different tickers on the client or server, only tick one side to begin with,
        // or only return a ticker for some blockstates (e.g. when using a "my machine is working" blockstate property).
        return createTickerHelper(type, COAL_GENERATOR_BLOCK_ENTITY.get(), CoalPoweredHeatGeneratorBlockEntity::staticTick);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemInteractionWrapper wrapper = new ItemInteractionWrapper(item, state, level, pos, player, hand, hitResult);

        if(level.getBlockEntity(pos) instanceof CoalPoweredHeatGeneratorBlockEntity be){
            ItemInteractionResult result = be.click(wrapper);
            if(result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION){
                return super.useItemOn(item,state,level,pos,player,hand,hitResult);
            }else{
                return result;
            }
        }

        return super.useItemOn(item,state,level,pos,player,hand,hitResult);
    }
}
