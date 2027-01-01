package asof.heated_constructs.network.heat.connection;

import asof.heated_constructs.network.heat.HeatNetwork;

import javax.annotation.Nullable;

public interface HeatNetworkMember {

    void leftNetwork(@Nullable HeatNetwork network);

    void joinedNewNetwork(HeatNetwork network);

    HeatNetwork getCurrentNetwork();

    void onNetworkChanged();

    int getDrain();

    int getProduction();
}
