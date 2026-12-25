package asof.heated_constructs.fluid_network;

public enum PipeNodeLabel {
    INPUT,
    OUTPUT,
    UNCLEAR;

    static FlowDirection compare(PipeNodeLabel negative, PipeNodeLabel positive){
        if(positive == null && negative == null) return FlowDirection.MIXED;
        if(negative == INPUT && (positive != INPUT)) return FlowDirection.NEGATIVE;
        if(positive == INPUT && (negative != INPUT)) return FlowDirection.POSITIVE;
        if(negative == OUTPUT && (positive != OUTPUT)) return FlowDirection.POSITIVE;
        if(positive == OUTPUT && (negative != OUTPUT)) return FlowDirection.NEGATIVE;
        return FlowDirection.STANDSTILL;
    }
}
