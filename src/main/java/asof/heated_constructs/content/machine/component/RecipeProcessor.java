package asof.heated_constructs.content.machine.component;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

public class RecipeProcessor<T extends Recipe<I>, I extends RecipeInput> {
    public int speed = 1;
    ResourceLocation currentRecipe = null;
    int currentProgress = 0;
    int totalProgress = 0;
    RecipeType<T> recipeType;
    // called whenever the current recipe changes, called with null when changing from something to
    // nothing
    Consumer<T> recipeChangedCallback;
    // called whenever the current recipe completes a craft
    Consumer<T> recipeFinishedCallback;
    Function<T, Integer> recipeDurationGetter;
    Supplier<I> inputSupplier;

    public RecipeProcessor(
            RecipeType<T> recipeType,
            Consumer<T> recipeChangedCallback,
            Consumer<T> recipeFinishedCallback,
            Function<T, Integer> recipeDurationGetter,
            Supplier<I> inputSupplier
    ) {
        this.recipeType = recipeType;

        this.recipeChangedCallback = recipeChangedCallback;
        this.recipeFinishedCallback = recipeFinishedCallback;
        this.recipeDurationGetter = recipeDurationGetter;
        this.inputSupplier = inputSupplier;
    }

    void startRecipe(
            RecipeHolder<T> recipe,
            I input,
            Level level
    ) {

        if (recipe.value().matches(input, level)) {
            this.currentRecipe = recipe.id();
            this.currentProgress = 0;
            this.totalProgress = recipeDurationGetter.apply(recipe.value());
            recipeChangedCallback.accept(recipe.value());
        }
    }

    public void clearRecipe() {
        this.currentRecipe = null;
        this.currentProgress = 0;
        this.totalProgress = 0;
        recipeChangedCallback.accept(null);
    }

    // returns null if either there's no current recipe or the current recipe id does not refer to
    // an actual recipe
    @Nullable
    T getCurrentRecipeInstance(RecipeManager manager) {
        if (currentRecipe == null) {
            return null;
        }

        Optional<RecipeHolder<?>> optionalRecipe = manager.byKey(currentRecipe);
        if (optionalRecipe.isEmpty()) {
            return null;
        }
        Recipe<?> recipe = optionalRecipe.get().value();
        if (recipe.getType() == recipeType) {
            return (T) recipe;
        }

        return null;
    }

    // call every tick the recipe should be running/trying to start running.
    public void tick(
            RecipeManager manager,
            Level level
    ) {
        I input = inputSupplier.get();

        T recipe = getCurrentRecipeInstance(manager);

        if (recipe == null) {
            if (currentRecipe != null) {
                clearRecipe();
            }
            List<RecipeHolder<T>> recipes = manager.getRecipesFor(recipeType, input, level);
            if (!recipes.isEmpty()) {
                startRecipe(recipes.getFirst(), input, level);
            }
        }

        if (recipe != null) {
            if (recipe.matches(input, level)) {
                currentProgress += speed;
                if (currentProgress >= totalProgress) {
                    currentProgress -= totalProgress;

                    recipeFinishedCallback.accept(recipe);

                    if (!recipe.matches(inputSupplier.get(), level)) {
                        clearRecipe();
                    }
                }
            } else {
                clearRecipe();
            }
        }
    }

    // serialization stuff..

    public CompoundTag toTag() {
        CompoundTag recipeData = new CompoundTag();
        if (this.currentRecipe != null) {
            recipeData.putString("currentRecipe", this.currentRecipe.toString());
            recipeData.putInt("currentProgress", this.currentProgress);
            recipeData.putInt("totalProgress", this.totalProgress);
            recipeData.putInt("speed", this.speed);
        }

        return recipeData;
    }

    public void fromTag(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("currentRecipe"));
        if (id != null && tag.getInt("totalProgress") > 0) {
            this.currentRecipe = id;
            this.currentProgress = tag.getInt("currentProgress");
            this.totalProgress = tag.getInt("totalProgress");
            this.speed = tag.getInt("speed");
        } else {
            this.currentRecipe = null;
            this.currentProgress = 0;
            this.totalProgress = 0;
            this.speed = 1;
        }
    }

    public double getProgress() {
        return this.totalProgress > 0 ? (double) this.currentProgress / this.totalProgress : 0;
    }

    public boolean isProcessing() {
        return this.currentRecipe != null;
    }
}
