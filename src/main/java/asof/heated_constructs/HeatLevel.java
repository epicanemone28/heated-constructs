package asof.heated_constructs;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum HeatLevel implements StringRepresentable {
    UNHEATED("unheated"),
    HEATED("heated"),
    SMOLDERING("smoldering"),
    GLOWING("glowing");

    private final String name;
    private HeatLevel(String name){
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.name;
    }
}
