package asof.heated_constructs.blocks.machines.mixer.scarmetal_saw;

import asof.heated_constructs.fluid_network.FluidNetworkTarget;
import asof.heated_constructs.fluid_network.graph.PipeNodeEndpoint;
import asof.heated_constructs.fluid_network.graph.PipeNodeInput;
import asof.heated_constructs.fluid_network.graph.PipeNodeOutput;
import asof.heated_constructs.fluid_network.graph.PipeSpan;
import asof.heated_constructs.heat_network.HeatConductingBlock;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.helpers.LevelBlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterBlockEntities.MIXER_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterBlockEntities.SCARMETAL_SAW_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;

@ParametersAreNonnullByDefault
public class MixerBlock extends Block implements HeatConductingBlock, EntityBlock, FluidNetworkTarget {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MixerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(heatLevelProperty);
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        state = state.setValue(FACING,context.getHorizontalDirection().getCounterClockWise());
        return state;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(0,0,0,16,16,16);
    }

    @Override
    public boolean faceConductive(BlockState state, Direction direction) {
        return direction != Direction.UP;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new MixerBlockEntity(blockPos,blockState);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean p_60519_) {
        super.onRemove(state, level, pos, newState, p_60519_);
        Containers.dropContentsOnDestroy(state,newState,level,pos);
    }

    // We use a second method here due to generic conversions
    // If extending `BaseEntityBlock`, this method is also available there as a protected static method
    private static <E extends BlockEntity, A extends BlockEntity> @Nullable BlockEntityTicker<A> createTickerHelper(
            BlockEntityType<A> type, BlockEntityType<E> checkedType, BlockEntityTicker<? super E> ticker
    ) {
        //noinspection unchecked
        return checkedType == type ? (BlockEntityTicker<A>) ticker : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        // You can return different tickers here, depending on whatever factors you want. A common use case would be
        // to return different tickers on the client or server, only tick one side to begin with,
        // or only return a ticker for some blockstates (e.g. when using a "my machine is working" blockstate property).
        return createTickerHelper(type, MIXER_BLOCK_ENTITY.get(), MixerBlockEntity::staticTick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if(level.getBlockEntity(pos) instanceof MixerBlockEntity entity){
            entity.animateTick();
        }
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemInteractionWrapper wrapper = new ItemInteractionWrapper(item, state, level, pos, player, hand, hitResult);

        if(level.getBlockEntity(pos) instanceof MixerBlockEntity be) {
            ItemInteractionResult result = be.click(wrapper);
            if(result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION){
                return super.useItemOn(item,state,level,pos,player,hand,hitResult);
            }else{
                return result;
            }
        }

        return super.useItemOn(item,state,level,pos,player,hand,hitResult);
    }

    @Override
    public PipeNodeEndpoint getNode(LevelBlockFace face) {
        if(face.getBlockEntity() instanceof MixerBlockEntity be){
            if(face.getBlockState().getValue(FACING).getOpposite() == face.getFace()) return be.fluidInput;
            if(face.getFace() == Direction.DOWN) return be.fluidOutput;
        }
        return null;
    }
}
