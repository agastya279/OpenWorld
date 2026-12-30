package openworld.core;

/** A shaped or shapeless crafting recipe. */
public final class Recipe {
    public final String name;
    public final int outputId;
    public final int outputCount;
    public final boolean shapeless;
    public final String[] pattern;     // shaped rows, ' ' = empty
    public final int[] ingredients;    // shapeless item ids
    public final boolean requiresFurnace;

    public Recipe(String name, int outputId, int outputCount, boolean shapeless,
                  String[] pattern, int[] ingredients, boolean requiresFurnace) {
        this.name = name;
        this.outputId = outputId;
        this.outputCount = outputCount;
        this.shapeless = shapeless;
        this.pattern = pattern;
        this.ingredients = ingredients;
        this.requiresFurnace = requiresFurnace;
    }

    public static Recipe shaped(String name, int outputId, int outputCount, String... pattern) {
        return new Recipe(name, outputId, outputCount, false, pattern, null, false);
    }

    public static Recipe smelt(String name, int outputId, int outputCount, int... ingredients) {
        return new Recipe(name, outputId, outputCount, true, null, ingredients, true);
    }

    public static Recipe shapeless(String name, int outputId, int outputCount, int... ingredients) {
        return new Recipe(name, outputId, outputCount, true, null, ingredients, false);
    }

    public String description() {
        return outputCount + "x " + Items.get(outputId).name;
    }
}
