package asof.heated_constructs.client.model;

import asof.heated_constructs.HeatedConstructs;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;

public class HeatReactingGeometryLoader implements IGeometryLoader<MyGeometry> {
    public static final HeatReactingGeometryLoader INSTANCE = new HeatReactingGeometryLoader();
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "heat_reacting");

    private HeatReactingGeometryLoader() {}

    @Override
    public MyGeometry read(
            JsonObject jsonObject,
            JsonDeserializationContext context
    )
            throws JsonParseException {
        // Delegate to the vanilla deserializer without recursively invoking this loader.
        jsonObject.remove("loader");
        return new MyGeometry(context.deserialize(jsonObject, BlockModel.class));
    }
}
