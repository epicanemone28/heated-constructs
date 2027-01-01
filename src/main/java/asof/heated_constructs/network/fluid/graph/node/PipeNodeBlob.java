package asof.heated_constructs.network.fluid.graph.node;

import asof.heated_constructs.network.fluid.graph.PipeNode;
import asof.heated_constructs.network.fluid.graph.PipeSpan;

import java.util.HashSet;
import java.util.Set;

public class PipeNodeBlob extends PipeNode {
    public Set<PipeSpan> connections = new HashSet<>();

    @Override
    protected boolean isDisabled() {
        return false;
    }

    @Override
    public void joinSpan(PipeSpan span) {
        connections.add(span);
    }

    @Override
    public void leaveSpan(PipeSpan span) {
        connections.remove(span);
    }
}
