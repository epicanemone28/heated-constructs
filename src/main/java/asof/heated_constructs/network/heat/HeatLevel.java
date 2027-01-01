package asof.heated_constructs.network.heat;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Objects;

public enum HeatLevel implements StringRepresentable {
    UNHEATED("unheated", 0),
    HEATED("heated", 1),
    SMOLDERING("smoldering", 10),
    GLOWING("glowing", 100),
    CHILLED("chilled", -1),
    FROZEN("frozen", -100);

    private final String name;
    private final int heatValue;

    private HeatLevel(
            String name,
            int heatValue
    ) {
        this.name = name;
        this.heatValue = heatValue;
    }

    public static HashMap<HeatLevel, ModelResourceLocation> getVariants(ResourceLocation basePath) {
        HashMap<HeatLevel, ModelResourceLocation> resourceLocations = new HashMap<>();
        for (HeatLevel heatLevel : HeatLevel.values()) {
            resourceLocations.put(heatLevel, ModelResourceLocation.standalone(heatLevel.transformName(basePath)));
        }
        return resourceLocations;
    }

    // returns a representation of the heat level as an integer
    // not strictly related to anything, just for comparisons
    public int getHeatValue() {
        return heatValue;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.name;
    }

    private @NotNull ResourceLocation transformName(ResourceLocation resourceLocation) {
        String resourcePath = resourceLocation.getPath();
        if (!Objects.equals(this.name, "unheated")) {
            resourcePath += "_" + this.name;
        }
        return ResourceLocation.fromNamespaceAndPath(resourceLocation.getNamespace(), resourcePath);
    }
}
