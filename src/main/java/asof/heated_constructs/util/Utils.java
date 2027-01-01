package asof.heated_constructs.util;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Consumer;

public class Utils {
    public static boolean isDirNegative(Direction direction) {
        return direction.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
    }

    public static boolean isDirPositive(Direction direction) {
        return direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    @SuppressWarnings("unchecked")
    public static <E extends BlockEntity, T extends BlockEntity>
            BlockEntityTicker<T> createTickerHelper(
                    BlockEntityType<T> type,
                    BlockEntityType<E> expectedType,
                    Consumer<? super E> tick
            ) {
        if (type != expectedType) {
            return null;
        }

        BlockEntityTicker<E> ticker = (level, pos, state, entity) -> tick.accept(entity);

        return (BlockEntityTicker<T>) ticker;
    }
}
