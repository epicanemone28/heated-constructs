package asof.heated_constructs.fluid_network.graph;

import java.util.HashSet;
import java.util.Set;

public class PipeNodeBlob extends PipeNode {
    Set<PipeSpan> connections = new HashSet<>();

    @Override
    boolean isDisabled() {
        return false;
    }

    @Override
    public void joinSpan(PipeSpan span) {
        connections.add(span);
    }
}
