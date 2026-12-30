package asof.heated_constructs.datagen;

import com.google.gson.JsonObject;
import net.minecraft.data.PackOutput;

import java.util.List;

/**
 * Maps the forge percentage digits and recipe markers to the rows of the bitmap font.
 */
public final class PercentageFontProvider extends JsonProvider {
    /**
     * @param output shared pack output supplied by the data generator
     */
    public PercentageFontProvider(PackOutput output) {
        super(output, PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    protected void generate() {
        JsonObject bitmap = object("type", "bitmap", "file", "heated_constructs:font/percentage.png",
                "ascent", 7, "chars", List.of("012345", "6789#%", "ABCDE?"));
        add("font/percentage", object("providers", List.of(bitmap)));
    }
}
