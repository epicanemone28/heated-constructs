package asof.heated_constructs.blocks.machines.blast_alloy_forge;

import asof.heated_constructs.recipes.blast_alloy_forge.ForgeRecipeMatch;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.Random;

@ParametersAreNonnullByDefault
public class BlastAlloyForgeScreen extends AbstractContainerScreen<BlastAlloyForgeMenu> {
    public BlastAlloyForgeScreen(BlastAlloyForgeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RecipeManager manager = minecraft.level.getRecipeManager();

        NonNullList<ItemStack> items = NonNullList.create();
        for(int i = 0; i < menu.forgeSlots.length; i++){
            items.add(menu.forgeSlots[i].getItem());
        }


        List<ForgeRecipeMatch> matches = ForgeRecipeMatch.getAllRecipes(manager,minecraft.level,items);

        int drawY = 0;
        for(ForgeRecipeMatch m : matches){
            Random random = new Random();
            random.setSeed(m.recipe.hashCode());

            int color = FastColor.ARGB32.color(
                    random.nextInt(256),
                    random.nextInt(256),
                    random.nextInt(256)
            );

            guiGraphics.drawString(minecraft.font,m.id.toString(),leftPos+70,topPos+drawY,color);
            drawY += 10;

            for(int i : m.slots){
                int x = leftPos+menu.forgeSlots[i].x;
                int y = topPos+menu.forgeSlots[i].y;

                if(!menu.forgeSlots[i].getItem().isEmpty()){
                    guiGraphics.fill(x,y,x+17,y+17, color);
                }
            }
        }
    }
}
