package asof.heated_constructs.content.machine.forge;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.recipe.forging.ForgeRecipeMatch;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Random;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class BlastAlloyForgeScreen extends AbstractContainerScreen<BlastAlloyForgeMenu> {
    private static final DecimalFormat twoZeros = new DecimalFormat("00");
    private static final Style percentFontStyle =
            Style.EMPTY.withFont(
                    ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "percentage"));
    private static final int[] colors =
            new int[] {
                FastColor.ARGB32.opaque(0xff4040),
                FastColor.ARGB32.opaque(0xffb340),
                FastColor.ARGB32.opaque(0xd9ff40),
                FastColor.ARGB32.opaque(0x50ff40),
                FastColor.ARGB32.opaque(0x40cdff),
                FastColor.ARGB32.opaque(0x648bff),
                FastColor.ARGB32.opaque(0xcb51e3)
            };

    public BlastAlloyForgeScreen(
            BlastAlloyForgeMenu menu,
            Inventory playerInventory,
            Component title
    ) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderBg(
            GuiGraphics guiGraphics,
            float partialTick,
            int mouseX,
            int mouseY
    ) {
        RecipeManager manager = minecraft.level.getRecipeManager();

        NonNullList<ItemStack> items = NonNullList.create();
        for (int i = 0; i < menu.forgeSlots.length; i++) {
            items.add(menu.forgeSlots[i].getItem());
        }

        ResourceLocation background =
                ResourceLocation.fromNamespaceAndPath(
                        HeatedConstructs.MOD_ID, "textures/gui/container/blast_alloy_forge.png");
        guiGraphics.blit(background, leftPos, topPos, 0, 0, 176, 166);

        List<ForgeRecipeMatch> matches = ForgeRecipeMatch.getAllRecipes(manager, minecraft.level, items);

        int[][] lightPositions =
                new int[][] {
                    {71, 24},
                    {68, 35},
                    {71, 47},
                    {69, 56}
                };

        for (int matchI = 0; matchI < matches.size(); matchI++) {
            ForgeRecipeMatch m = matches.get(matchI);

            Random random = new Random();
            random.setSeed(m.recipe.hashCode() + 2);

            int color = colors[matchI % colors.length];

            List<ItemStack> inputItems = m.slots.stream().map(v -> menu.forgeSlots[v].getItem()).toList();
            double probability = m.recipe.probability(inputItems);

            MutableComponent recipeText = Component.empty();
            String id = m.id.toString();

            // TODO: make recipe chance a thing and then display it here. also maybe fudge the
            // numbers because people hate actual RNG
            recipeText.append(Component.literal(twoZeros.format(probability * 100) + "%").withStyle(percentFontStyle));

            recipeText.append(Component.literal("ABCDE".charAt(matchI % 5) + "?").withStyle(percentFontStyle));
            recipeText.append(Component.literal(" +"));

            // TODO: replace with something in the recipe data itself..
            if (id.contains("alloy")) {
                recipeText.append(Component.translatable("heated_constructs.recipe_verb.alloying"));
            } else {
                recipeText.append(Component.translatable("heated_constructs.recipe_verb.forging"));
            }

            guiGraphics.setColor(
                    FastColor.ARGB32.red(color) / 255f,
                    FastColor.ARGB32.green(color) / 255f,
                    FastColor.ARGB32.blue(color) / 255f,
                    0.1f);

            if (matchI < 4) {
                int[] lightPos = lightPositions[matchI];
                guiGraphics.blit(background, leftPos + lightPos[0], topPos + lightPos[1], 200, 0, 4, 4);
            }

            for (int i : m.slots) {
                int x = leftPos + menu.forgeSlots[i].x;
                int y = topPos + menu.forgeSlots[i].y;
                guiGraphics.blit(background, x - 1, y - 1, 200, 88 + (matchI % colors.length) * 24, 18, 18);
            }
            guiGraphics.setColor(1, 1, 1, 1);

            guiGraphics.drawString(minecraft.font, recipeText, leftPos + 79, topPos + 21 + matchI * 11, color);
        }
    }

    @Override
    public void render(
            GuiGraphics guiGraphics,
            int x,
            int y,
            float dt
    ) {
        super.render(guiGraphics, x, y, dt);
    }

    @Override
    protected void renderTooltip(
            GuiGraphics guiGraphics,
            int x,
            int y
    ) {
        super.renderTooltip(guiGraphics, x, y);
    }
}
