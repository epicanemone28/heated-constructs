package asof.heated_constructs.helpers;

import net.minecraft.core.Direction;

public class Utils {
    public static boolean isDirNegative(Direction direction){
        return direction.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
    }
    public static boolean isDirPositive(Direction direction){
        return direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }
}
