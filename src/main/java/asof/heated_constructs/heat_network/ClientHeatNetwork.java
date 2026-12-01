package asof.heated_constructs.heat_network;

import net.minecraft.world.level.LevelAccessor;

import java.util.UUID;

public class ClientHeatNetwork implements HeatNetwork {
    private final int size;
    public final UUID networkId;

    ClientHeatNetwork(UUID networkId, int size){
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
