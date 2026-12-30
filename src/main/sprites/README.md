# Heat textures

Edit the PNG sheets in `scarmetal/`. Use lowercase resource names and seven
16×16 frames stacked vertically (16×112 pixels). Frame numbers start at zero.

| Variant                 | Frames |
|-------------------------|--------|
| Frozen                  | 0      |
| Chilled                 | 1      |
| Unheated (base texture) | 2      |
| Heated                  | 3–4    |
| Smoldering              | 4–5    |
| Glowing                 | 6      |

Frame 4 is shared. The two animations interpolate with a frame time of 120 ticks.
Keep filenames stable because the models use them as resource identifiers.

Gradle runs `generateHeatTextures` during resource processing. Run it directly
to preview the results in `build/generated/resources/heat/`. Only the source
sheets belong in version control. No npm install or separate data run is needed.
