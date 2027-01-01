package asof.heated_constructs.network.fluid.graph;

import asof.heated_constructs.network.fluid.FlowDirection;

public enum PipeNodeLabel {
    INPUT,
    OUTPUT,
    DEAD_END,
    UNCLEAR;

    public static FlowDirection compare(
            PipeNodeLabel negative,
            PipeNodeLabel positive
    ) {
        if (positive == null && negative == null) {
            return FlowDirection.MIXED;
        }

        if (positive == DEAD_END) {
            return FlowDirection.STANDSTILL;
        }
        if (negative == DEAD_END) {
            return FlowDirection.STANDSTILL;
        }

        if (negative == INPUT && (positive != INPUT)) {
            return FlowDirection.NEGATIVE;
        }
        if (positive == INPUT && (negative != INPUT)) {
            return FlowDirection.POSITIVE;
        }
        if (negative == OUTPUT && (positive != OUTPUT)) {
            return FlowDirection.POSITIVE;
        }
        if (positive == OUTPUT && (negative != OUTPUT)) {
            return FlowDirection.NEGATIVE;
        }
        return FlowDirection.STANDSTILL;
    }
}
