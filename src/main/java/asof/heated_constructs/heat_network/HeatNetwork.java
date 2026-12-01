package asof.heated_constructs.heat_network;

import net.minecraft.world.level.LevelAccessor;

/** all the actual logic is present in {@link ServerHeatNetwork}, this interface exists for lying to clients */
public interface HeatNetwork {
    void notifyChange(LevelAccessor level);
    int getSize();
}
