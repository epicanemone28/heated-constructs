package asof.heated_constructs.integration;

/**
 * Centers each row of up to three 18-pixel slots within a 56-pixel recipe area.
 * Coordinates refer to the slot border. JEI draws the ingredient one pixel inside it.
 */
public final class RecipeGrid {
    private RecipeGrid() {}

    public static int x(
            int center,
            int index,
            int count
    ) {
        int columns = Math.min(3, count - index / 3 * 3);
        return center - columns * 9 + index % 3 * 18;
    }

    public static int y(
            int index,
            int count
    ) {
        return 28 - ((count + 2) / 3) * 9 + index / 3 * 18;
    }
}
