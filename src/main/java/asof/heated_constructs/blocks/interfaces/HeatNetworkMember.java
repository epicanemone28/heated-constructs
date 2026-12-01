package asof.heated_constructs.blocks.interfaces;

import asof.heated_constructs.blocks.HeatNetwork;

import javax.annotation.Nullable;


public interface HeatNetworkMember {

    public void leftNetwork(@Nullable HeatNetwork network);
    public void joinedNewNetwork(HeatNetwork network);
    public HeatNetwork getCurrentNetwork();

    public void networkStatusChanged();

    public int getDrain();
    public int getProduction();
}
