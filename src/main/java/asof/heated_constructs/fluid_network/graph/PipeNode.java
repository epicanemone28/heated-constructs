package asof.heated_constructs.fluid_network.graph;


import asof.heated_constructs.fluid_network.PipeNodeLabel;

public abstract class PipeNode {
    abstract boolean isDisabled();

    public abstract void joinSpan(PipeSpan span);
    public abstract void leaveSpan(PipeSpan span);

    PipeNodeLabel label = null;


    public void clearLabel() {
        this.label = null;
    }

    public void setLabel(PipeNodeLabel label) {
        this.label = label;
    }

    public PipeNodeLabel getLabel() {
        return label;
    }

}
