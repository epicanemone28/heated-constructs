package asof.heated_constructs;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

import static asof.heated_constructs.HeatedConstructs.MODID;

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
    private @NotNull ResourceLocation transformName(ResourceLocation rs){
        String rsName = rs.getPath();
        if(!Objects.equals(this.name, "unheated")) rsName += "_" + this.name;
        return ResourceLocation.fromNamespaceAndPath(rs.getNamespace(),rsName);
    }

    public static HashMap<HeatLevel, ModelResourceLocation> getVariants(ResourceLocation basePath){
        HashMap<HeatLevel, ModelResourceLocation> resourceLocations = new HashMap<>();
        for(HeatLevel heatLevel : HeatLevel.values()){
            resourceLocations.put(heatLevel,ModelResourceLocation.standalone(heatLevel.transformName(basePath)));
        }
        return resourceLocations;
    }
}
