package asof.heated_constructs.network.heat;

import net.minecraft.world.level.LevelAccessor;

import java.util.UUID;

public class ClientHeatNetwork implements HeatNetwork {
    public final UUID networkId;
    private final int size;

    ClientHeatNetwork(
            UUID networkId,
            int size
    ) {
        this.size = size;
        this.networkId = networkId;
    }

    @Override
    public void notifyChange(LevelAccessor level) {
        // do nothing!!
    }

    @Override
    public int getSize() {
        return size;
    }
}
