package asof.heated_constructs.network.fluid;

import net.minecraft.util.StringRepresentable;

import org.jetbrains.annotations.NotNull;

public enum FlowDirection implements StringRepresentable {
    STANDSTILL("standstill"),
    MIXED("mixed"),
    POSITIVE("positive"),
    NEGATIVE("negative");

    String name;

    FlowDirection(String name) {
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name;
    }
}
