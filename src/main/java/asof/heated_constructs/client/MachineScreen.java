package asof.heated_constructs.client;

import asof.heated_constructs.content.machine.base.MachineMenu;
import asof.heated_constructs.content.machine.depot.ShuntDepotBlockEntity;
import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/** Displays the shared machine inventory with heat, processing and fuel status where applicable. */
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
	private static final int COPPER = 0xFFE7A66B;
	private static final int TEXT = 0xFFF5EBDD;
	private static final int STEEL = 0xFF303940;
	private static final int INSET = 0xFF141B20;

	public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageHeight = 192;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		g.pose().pushPose();
		g.pose().translate(leftPos, topPos, 0);
		g.fill(0, 0, imageWidth, imageHeight, 0xFF100F10);
		g.fill(1, 1, 175, 191, 0xFF59636A);
		g.fill(2, 2, 174, 190, STEEL);
		g.fill(2, 2, 174, 22, 0xFF22292E);
		g.fill(2, 22, 174, 23, COPPER);
		g.fill(7, 89, 169, 90, 0xFF576168);
		g.renderItem(menu.machine.getBlockState().getBlock().asItem().getDefaultInstance(), 6, 4);
		for (var slot : menu.slots) {
			int x = slot.x, y = slot.y;
			g.fill(x - 1, y - 1, x + 17, y + 17, slot.index < menu.count ? COPPER : 0xFF58626A);
			g.fill(x, y, x + 16, y + 16, INSET);
		}
		if (!(menu.machine instanceof ShuntDepotBlockEntity)) {
			g.fill(96, 53, 167, 59, INSET);
			int pixels = Math.max(menu.progress(), 0) * 69 / 100;
			if (pixels > 0) g.fill(97, 54, 97 + pixels, 58, COPPER);
		}
		g.pose().popPose();
	}

	private void label(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
		float scale = Math.min(1f, (float) width / Math.max(font.width(text), 1));
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0);
		graphics.pose().scale(scale, scale, 1);
		graphics.drawString(font, text, 0, 0, color, false);
		graphics.pose().popPose();
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
		label(g, title, 26, 8, 142, TEXT);
		label(g, playerInventoryTitle, 8, 95, 160, TEXT);
		var state = menu.machine.getBlockState();
		if (state.hasProperty(ModBlocks.HEAT_LEVEL)) {
			var heat = state.getValue(ModBlocks.HEAT_LEVEL);
			label(g, Component.translatable(MOD_ID + ".jade.heat." + heat.getSerializedName()), 96, 28, 71, COPPER);
		}
		if (menu.machine instanceof ShuntDepotBlockEntity) {
			label(g, Component.translatable(MOD_ID + ".machine.items"), 96, 47, 71, TEXT);
			return;
		}
		var status = menu.progress() < 0 ? Component.translatable(MOD_ID + ".machine.idle")
				: Component.translatable(MOD_ID + ".jade.progress", menu.progress());
		label(g, status, 96, 41, 71, TEXT);
		if (menu.machine instanceof CoalPoweredHeatGeneratorBlockEntity) {
			label(g, Component.translatable(MOD_ID + ".machine.fuel"), 22, 34, 35, TEXT);
			label(g, Component.translatable(MOD_ID + ".machine.grill"), 68, 34, 26, TEXT);
			label(g, Component.translatable(MOD_ID + ".jade.fuel", menu.fuel()), 9, 73, 158, COPPER);
		} else if (menu.count == 1) {
			label(g, Component.translatable(MOD_ID + ".machine.input"), 43, 34, 50, TEXT);
		}
	}
}
