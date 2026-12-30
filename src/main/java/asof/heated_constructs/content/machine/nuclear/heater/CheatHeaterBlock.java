package asof.heated_constructs.content.machine.nuclear.heater;

import asof.heated_constructs.network.heat.connection.HeatConductingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.registry.ModBlockEntities.CHEAT_HEATER_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class CheatHeaterBlock extends Block implements HeatConductingBlock, EntityBlock {


    public CheatHeaterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new CheatHeaterBlockEntity(blockPos,blockState);
    }
}
