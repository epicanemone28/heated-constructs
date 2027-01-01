package asof.heated_constructs.client;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.content.block.ConveyorBeltBlockEntity;
import asof.heated_constructs.content.machine.base.AbstractHeatMachineBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import java.util.List;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID, value = Dist.CLIENT)
public final class MachineSlotDebug {
    private MachineSlotDebug() {}

    @SubscribeEvent
    public static void appendSlots(CustomizeGuiOverlayEvent.DebugText event) {
        if (FMLEnvironment.production) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null
                || minecraft.showOnlyReducedInfo()
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockEntity target = minecraft.level.getBlockEntity(hit.getBlockPos());
        List<String> lines = event.getRight();
        if (target instanceof AbstractHeatMachineBlockEntity machine && machine.getSlots() > 0) {
            lines.add("");
            for (int slot = 0; slot < machine.getSlots(); slot++) {
                lines.add("Slot " + slot + ": " + describe(machine.getStackInSlot(slot)));
            }
            for (ItemStack stack : machine.waitingOutputs()) {
                lines.add("Waiting: " + describe(stack));
            }
        } else if (target instanceof ConveyorBeltBlockEntity belt) {
            lines.add("Belt slot 0: " + describe(belt.stack()));
        }
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "empty" : stack.getCount() + " x " + BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
