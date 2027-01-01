package asof.heated_constructs.network.fluid.graph;

public abstract class PipeNode {
    PipeNodeLabel label = null;

    public final boolean enabled() {
        return !isDisabled();
    }

    protected abstract boolean isDisabled();

    public abstract void joinSpan(PipeSpan span);

    public abstract void leaveSpan(PipeSpan span);

    public void clearLabel() {
        this.label = null;
    }

    public PipeNodeLabel getLabel() {
        return label;
    }

    public void setLabel(PipeNodeLabel label) {
        this.label = label;
    }
}
