package asof.heated_constructs.heat_network;


import javax.annotation.Nullable;


public interface HeatNetworkMember {

    void leftNetwork(@Nullable HeatNetwork network);
    void joinedNewNetwork(HeatNetwork network);
    HeatNetwork getCurrentNetwork();

    void onNetworkChanged();

    int getDrain();
    int getProduction();
}
