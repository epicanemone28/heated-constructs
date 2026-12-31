package asof.heated_constructs.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

public class HeatReactingGeometryLoader implements IGeometryLoader<MyGeometry> {
    public static final HeatReactingGeometryLoader INSTANCE = new HeatReactingGeometryLoader();
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(MOD_ID,"heat_reacting");

    private HeatReactingGeometryLoader() {}

    @Override
    public MyGeometry read(JsonObject jsonObject, JsonDeserializationContext context) throws JsonParseException {
        // Trick the deserializer into thinking this is a normal model by removing the loader field and then passing it back into the deserializer.
        jsonObject.remove("loader");
        BlockModel base = context.deserialize(jsonObject, BlockModel.class);
        // other stuff here if needed
        return new MyGeometry(base);
    }
}

