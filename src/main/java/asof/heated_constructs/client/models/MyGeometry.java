package asof.heated_constructs.client.models;

import asof.heated_constructs.HeatLevel;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.ElementsModel;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static asof.heated_constructs.HeatedConstructs.MODID;

public class MyGeometry implements IUnbakedGeometry<MyGeometry> {
    private final BlockModel base;
    private final Map<Material, Map<HeatLevel,Material>> materialReplacements = new HashMap<>();

    // Store the block model for usage below.
    public MyGeometry(BlockModel base) {
        this.base = base;

        base.textureMap.forEach((string,tex)->{
            if(tex.left().isEmpty()) return;

            Material oldMaterial = tex.left().get();

            ResourceLocation parsed = oldMaterial.texture();
            ResourceLocation hotTex = parsed;
            Map<HeatLevel,Material> thisTexHeatMap = new HashMap<>();
            for(HeatLevel level : HeatLevel.values()){
                if(level == HeatLevel.UNHEATED){
                    thisTexHeatMap.put(level,oldMaterial);
                    continue;
                }
                // probably shouldn't be using the literal text of the resource location but :/
                if(parsed.getPath().contains("block/heated/")){
                    hotTex = parsed
                        .withPath(parsed.getPath().replace("block/heated/","block/heated/v/"))
                        .withSuffix("_"+level.getSerializedName())
                    ;
                }
                Material newMaterial = new Material(oldMaterial.atlasLocation(),hotTex);
                thisTexHeatMap.put(level,newMaterial);
            }
            this.materialReplacements.put(oldMaterial,thisTexHeatMap);
        });
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides) {
        Map<HeatLevel,BakedModel> bakedModelMap = new HashMap<>();

        for(HeatLevel level : HeatLevel.values()){
            BakedModel bakedBase = new ElementsModel(base.getElements()).bake(context, baker, (mat)->{
                Map<HeatLevel,Material> heatLevelMaterialMap = this.materialReplacements.get(mat);
                if(heatLevelMaterialMap == null) return spriteGetter.apply(mat);
                return spriteGetter.apply(heatLevelMaterialMap.get(level));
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
