package asof.heated_constructs.client.models;

import asof.heated_constructs.HeatLevel;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.ElementsModel;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@ParametersAreNonnullByDefault
public class MyGeometry implements IUnbakedGeometry<MyGeometry> {
    private final BlockModel base;
    private final Map<Material, Map<HeatLevel,Material>> materialReplacements = new HashMap<>();

    private Material getHeatedMaterial(HeatLevel level, ResourceLocation rs, Material baseMaterial){
        if(level == HeatLevel.UNHEATED) return baseMaterial;

        if(!rs.getPath().contains("block/heated/")) return baseMaterial;

        return new Material(
                baseMaterial.atlasLocation(),
                rs
                .withPath(rs.getPath().replace("block/heated/", "block/heated/v/"))
                .withSuffix("_" + level.getSerializedName())
        );
    }

    // Store the block model for usage below.
    public MyGeometry(BlockModel base) {
        this.base = base;

        base.textureMap.forEach((string,tex)->{
            if(tex.left().isEmpty()) return;

            Material oldMaterial = tex.left().get();

            ResourceLocation rs = oldMaterial.texture();
            Map<HeatLevel,Material> thisTexHeatMap = new HashMap<>();

            for(HeatLevel level : HeatLevel.values()){
                thisTexHeatMap.put(level,getHeatedMaterial(level,rs,oldMaterial));
            }
            this.materialReplacements.put(oldMaterial,thisTexHeatMap);
        });
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides) {
        Map<HeatLevel,BakedModel> bakedModelMap = new HashMap<>();

        for(HeatLevel level : HeatLevel.values()){
            BakedModel bakedBase = new ElementsModel(base.getElements()).bake(context, baker, (mat)->{
                Map<HeatLevel,Material> mp = this.materialReplacements.get(mat);
                return spriteGetter.apply((mp != null) ? mp.get(level) : mat);
            }, modelState, overrides);

            bakedModelMap.put(level,bakedBase);
        }
        return new MyDynamicModel(bakedModelMap);
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        base.resolveParents(modelGetter);
    }

}
