package asof.heated_constructs.integration.jei;

import asof.heated_constructs.integration.RecipeGrid;
import asof.heated_constructs.recipe.forging.ForgingRecipe;
import asof.heated_constructs.recipe.forging.WeightedIngredient;
import asof.heated_constructs.recipe.mixing.MixingRecipe;
import asof.heated_constructs.recipe.rending.ChancedOutput;
import asof.heated_constructs.recipe.rending.RendingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

final class MachineCategory<R extends Recipe<?>> implements IRecipeCategory<RecipeHolder<R>> {
    private final RecipeType<RecipeHolder<R>> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable arrow;

    MachineCategory(
            RecipeType<RecipeHolder<R>> type,
            Block machine,
            IGuiHelper gui
    ) {
        this.type = type;
        title = machine.getName();
        icon = gui.createDrawableItemLike(machine);
        arrow = gui.getRecipeArrow();
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private static IRecipeSlotBuilder input(
            IRecipeLayoutBuilder builder,
            int index,
            int count
    ) {
        return builder.addInputSlot(
                        RecipeGrid.x(28, index, count) + 1, RecipeGrid.y(index, count) + 1)
                .setStandardSlotBackground();
    }

    private static IRecipeSlotBuilder output(
            IRecipeLayoutBuilder builder,
            int index,
            int count
    ) {
        return builder.addOutputSlot(
                        RecipeGrid.x(122, index, count) + 1, RecipeGrid.y(index, count) + 1)
                .setStandardSlotBackground();
    }

    private static void rolls(
            IRecipeLayoutBuilder builder,
            List<ChancedOutput> results,
            int index
    ) {
        int count = index + results.size();
        for (ChancedOutput roll : results) {
            IRecipeSlotBuilder slot = output(builder, index++, count).addItemStack(roll.getStack());
            if (roll.getChance() < 1) {
                slot.addRichTooltipCallback(
                        (view, tip) ->
                                tip.add(
                                        Component.translatable(
                                                "heated_constructs.jei.chance",
                                                Math.round(roll.getChance() * 10000) / 100.0)));
            }
        }
    }

    @Override
    public RecipeType<RecipeHolder<R>> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void setRecipe(
            IRecipeLayoutBuilder builder,
            RecipeHolder<R> holder,
            IFocusGroup focuses
    ) {
        if (holder.value() instanceof ForgingRecipe forge) {
            int index = 0;
            for (WeightedIngredient part : forge.getIngredientsAsList()) {
                IRecipeSlotBuilder slot =
                        input(builder, index++, forge.getIngredientsAsList().size())
                                .addIngredients(part.getIngredient());
                if (part.minFraction > 0 || part.maxFraction < 1) {
                    slot.addRichTooltipCallback(
                            (view, tip) ->
                                    tip.add(
                                            Component.translatable(
                                                    "heated_constructs.tooltip.recipe_range_fraction",
                                                    number(part.minFraction * 100),
                                                    number(part.maxFraction * 100))));
                }
            }
            output(builder, 0, 1).addItemStack(forge.getRawResult());
        } else if (holder.value() instanceof MixingRecipe mixer) {
            int index = 0;
            int inputs = mixer.getSizedIngredients().size() + (mixer.getInputFluid() == Fluids.EMPTY ? 0 : 1);
            if (mixer.getInputFluid() != Fluids.EMPTY) {
                input(builder, index++, inputs)
                        .addFluidStack(mixer.getInputFluid())
                        .setFluidRenderer(1000, false, 16, 16)
                        .addRichTooltipCallback(
                                (view, tip) ->
                                        tip.add(
                                                Component.translatable(
                                                        "heated_constructs.tooltip.fluid_threshold",
                                                        number(mixer.getMinFlow()))));
            }
            for (SizedIngredient part : mixer.getSizedIngredients()) {
                input(builder, index++, inputs).addItemStacks(Arrays.asList(part.getItems()));
            }
            int firstItem = 0;
            if (mixer.getOutputFluid() != Fluids.EMPTY) {
                output(builder, firstItem++, mixer.getResults().size() + 1)
                        .addFluidStack(mixer.getOutputFluid())
                        .setFluidRenderer(1000, false, 16, 16)
                        .addRichTooltipCallback(
                                (view, tip) ->
                                        tip.add(
                                                Component.translatable(
                                                        "heated_constructs.tooltip.fluid_throughput",
                                                        number(mixer.getMinFlow()),
                                                        number(mixer.getMaxFlow()))));
            }
            rolls(builder, mixer.getResults(), firstItem);
        } else if (holder.value() instanceof RendingRecipe saw) {
            input(builder, 0, 1).addItemStacks(Arrays.asList(saw.getIngredient().getItems()));
            rolls(builder, saw.getOutputList(), 0);
        }
    }

    @Override
    public void draw(
            RecipeHolder<R> holder,
            IRecipeSlotsView slots,
            GuiGraphics graphics,
            double mouseX,
            double mouseY
    ) {
        arrow.draw(graphics, (getWidth() - arrow.getWidth()) / 2, 28 - arrow.getHeight() / 2);
        Component note =
                switch (holder.value()) {
                    case ForgingRecipe forge ->
                            Component.translatable(
                                    "heated_constructs.jei.yield", number(forge.getOutputMult()));
                    case MixingRecipe mixer ->
                            Component.translatable(
                                    "heated_constructs.jei.duration",
                                    number(mixer.getDuration() / 20.0));
                    default -> Component.translatable("heated_constructs.jei.saw");
                };
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, note, (getWidth() - font.width(note)) / 2, 60, 0xFF444444, false);
    }
}
