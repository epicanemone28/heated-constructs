package asof.heated_constructs.fluid_network.graph;


public abstract class PipeNode {
    abstract boolean isDisabled();

    public abstract void joinSpan(PipeSpan span);
}
