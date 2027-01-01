package asof.heated_constructs.client.model;

import asof.heated_constructs.network.heat.HeatLevel;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
/** Bakes one model per heat level while sharing materials outside the heated texture directory. */
public class MyGeometry implements IUnbakedGeometry<MyGeometry> {
    private final BlockModel base;
    private final Map<Material, Map<HeatLevel, Material>> materialReplacements = new HashMap<>();

    public MyGeometry(BlockModel base) {
        this.base = base;

        base.textureMap.forEach(
                (string, tex) -> {
                    if (tex.left().isEmpty()) {
                        return;
                    }

                    Material oldMaterial = tex.left().get();

                    ResourceLocation resourceLocation = oldMaterial.texture();
                    Map<HeatLevel, Material> thisTexHeatMap = new HashMap<>();

                    for (HeatLevel level : HeatLevel.values()) {
                        thisTexHeatMap.put(level, getHeatedMaterial(level, resourceLocation, oldMaterial));
                    }
                    this.materialReplacements.put(oldMaterial, thisTexHeatMap);
                });
    }

    private Material getHeatedMaterial(
            HeatLevel level,
            ResourceLocation resourceLocation,
            Material baseMaterial
    ) {
        if (level == HeatLevel.UNHEATED) {
            return baseMaterial;
        }

        if (!resourceLocation.getPath().contains("block/heated/")) {
            return baseMaterial;
        }

        return new Material(
                baseMaterial.atlasLocation(),
                resourceLocation
                        .withPath(
                                resourceLocation
                                        .getPath()
                                        .replace("block/heated/", "block/heated/v/"))
                        .withSuffix("_" + level.getSerializedName()));
    }

    @Override
    public BakedModel bake(
            IGeometryBakingContext context,
            ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState modelState,
            ItemOverrides overrides
    ) {
        Map<HeatLevel, BakedModel> bakedModelMap = new HashMap<>();

        for (HeatLevel level : HeatLevel.values()) {
            BakedModel bakedBase =
                    base.bake(
                            baker,
                            material -> {
                                Map<HeatLevel, Material> replacements = this.materialReplacements.get(material);
                                return spriteGetter.apply(replacements != null ? replacements.get(level) : material);
                            },
                            modelState);

            bakedModelMap.put(level, bakedBase);
        }
        return new MyDynamicModel(bakedModelMap);
    }

    @Override
    public void resolveParents(
            Function<ResourceLocation, UnbakedModel> modelGetter,
            IGeometryBakingContext context
    ) {
        base.resolveParents(modelGetter);
    }
}
