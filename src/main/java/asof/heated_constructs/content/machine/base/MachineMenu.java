package asof.heated_constructs.content.machine.base;

import asof.heated_constructs.content.machine.generator.coal.CoalPoweredHeatGeneratorBlockEntity;
import asof.heated_constructs.content.machine.mixer.MixerBlockEntity;
import asof.heated_constructs.content.machine.saw.ScarmetalSawBlockEntity;
import asof.heated_constructs.registry.ModMenus;
import asof.heated_constructs.util.ItemInteractionWrapper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/**
 * Shared container for the stove, mixer, saw and depot. Machine slots precede the
 * player inventory and hotbar. Processing and output drops remain with the machine.
 */
public final class MachineMenu extends AbstractContainerMenu {
	public final AbstractHeatMachineBlockEntity machine;
	public final int count;
	private final DataSlot progress = DataSlot.standalone();
	private final DataSlot fuel = DataSlot.standalone();
	private boolean edited;

	/**
	 * Handles a sneaking empty-hand interaction on both sides.
	 * @return true when the gesture consumes the click, even if the inventory is locked
	 */
	public static boolean open(AbstractHeatMachineBlockEntity machine, ItemInteractionWrapper event) {
		if (!event.item().isEmpty() || !event.player().isShiftKeyDown()) return false;
		if (!event.level().isClientSide && machine.canOpen(event.player())) {
			event.player().openMenu(new SimpleMenuProvider((id, inventory, player) ->
					new MachineMenu(id, inventory, machine), machine.getDisplayName()), event.pos());
		}
		return true;
	}

	public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
		this(id, inventory, (AbstractHeatMachineBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
	}

	private MachineMenu(int id, Inventory inventory, AbstractHeatMachineBlockEntity machine) {
		super(ModMenus.MACHINE.get(), id);
		this.machine = machine;
		count = machine.getContainerSize();
		int columns = count == 9 ? 3 : Math.min(count, 2);
		int spacing = count == 2 ? 46 : 18;
		for (int i = 0; i < count; i++) {
			int x = 48 + (i % columns) * spacing - (columns - 1) * spacing / 2;
			int y = 48 + i / columns * 18 - (count / columns - 1) * 9;
			addSlot(new MachineSlot(i, x, y));
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 108 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 166));
		addDataSlot(progress);
		addDataSlot(fuel);
	}

	public int progress() {
		return progress.get();
	}

	public int fuel() {
		return fuel.get();
	}

	/** Applies a batch of slot edits before synchronizing progress and remaining fuel ticks. */
	@Override
	public void broadcastChanges() {
		if (!machine.getLevel().isClientSide && !machine.isRemoved()) {
			if (edited) {
				edited = false;
				if (machine instanceof CoalPoweredHeatGeneratorBlockEntity stove) stove.tryRefueling();
				machine.networkCircumstancesChanged();
				machine.updateStuff();
			}
			var processor = switch (machine) {
				case MixerBlockEntity mixer -> mixer.recipeProcessor;
				case ScarmetalSawBlockEntity saw -> saw.recipeProcessor;
				case CoalPoweredHeatGeneratorBlockEntity stove -> stove.recipeProcessor;
				default -> null;
			};
			progress.set(processor != null && processor.isProcessing()
					? Math.clamp((int) (processor.getProgress() * 100), 0, 100) : -1);
			if (machine instanceof CoalPoweredHeatGeneratorBlockEntity stove) fuel.set(stove.fuelLevel);
		}
		super.broadcastChanges();
	}

	@Override
	public boolean stillValid(Player player) {
		return machine.stillValid(player) && !machine.isRemoved();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		var slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		var stack = slot.getItem();
		var original = stack.copy();
		boolean moved = index < count ? moveItemStackTo(stack, count, slots.size(), true)
				: moveItemStackTo(stack, 0, count, false);
		if (!moved) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
		else slot.setChanged();
		slot.onTake(player, stack);
		return original;
	}

	private final class MachineSlot extends Slot {
		MachineSlot(int index, int x, int y) {
			super(MachineMenu.this.machine, index, x, y);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			edited = true;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			if (!(machine instanceof CoalPoweredHeatGeneratorBlockEntity)) return super.mayPlace(stack);
			if (getContainerSlot() == CoalPoweredHeatGeneratorBlockEntity.fuelInputSlot) return stack.getBurnTime(null) > 0;
			var level = machine.getLevel();
			return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent();
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			int limit = super.getMaxStackSize(stack);
			if (machine instanceof MixerBlockEntity) return Math.min(16, limit);
			if (machine instanceof CoalPoweredHeatGeneratorBlockEntity) {
				if (getContainerSlot() == CoalPoweredHeatGeneratorBlockEntity.cookingSlot) {
					return Math.min(limit, CoalPoweredHeatGeneratorBlockEntity.GRILL_CAPACITY);
				}
				int capacity = Math.max(CoalPoweredHeatGeneratorBlockEntity.FUEL_CAPACITY,
						CoalPoweredHeatGeneratorBlockEntity.FUEL_CAPACITY_BURNTIME / Math.max(1, stack.getBurnTime(null)));
				return Math.min(limit, capacity);
			}
			return limit;
		}
	}
}
