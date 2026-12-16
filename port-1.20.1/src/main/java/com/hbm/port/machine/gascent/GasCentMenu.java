package com.hbm.port.machine.gascent;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.gascent.GasCentrifugeRecipes.PseudoFluidType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineGasCent} with the original
 * coordinates: four take-only output slots at (71, 53) in a 2 x 2 grid, the battery slot at
 * (182, 71), the fluid identifier at (91, 15), the upgrade at (69, 15), the player rows at
 * (8, 122) and the hotbar at (8, 180).
 *
 * <p>The battery slot rejects everything because {@code IBatteryItem} is not ported, exactly like
 * the other ported machines. The identifier and upgrade slots accept their item so the GUI stays
 * usable; the original achieved that through its own transfer rules because the tile's
 * {@code isItemValidForSlot} was the base {@code false}.</p>
 */
public class GasCentMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public GasCentMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(GasCentEntity.INVENTORY_SIZE),
                new SimpleContainerData(GasCentEntity.DATA_COUNT));
    }

    public GasCentMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(GasCentRegistration.MACHINE_GAS_CENT_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, GasCentEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, GasCentEntity.DATA_COUNT);

        // Output, original 2 x 2 grid of SlotCraftingOutput.
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                addSlot(new Slot(container, j + i * 2, 71 + j * 18, 53 + i * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }
        // Battery (inert until IBatteryItem exists), fluid identifier, upgrade.
        addSlot(new Slot(container, GasCentEntity.SLOT_BATTERY, 182, 71) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, GasCentEntity.SLOT_FLUID, 91, 15) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        addSlot(new Slot(container, GasCentEntity.SLOT_UPGRADE, 69, 15) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(GasCentRegistration.UPGRADE_GC_SPEED.get()); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(data.get(GasCentEntity.DATA_POWER_LOW), data.get(GasCentEntity.DATA_POWER_HIGH)); }
    public int progress() { return data.get(GasCentEntity.DATA_PROGRESS); }
    public int maxProgress() { return Math.max(data.get(GasCentEntity.DATA_PROCESSING_SPEED), 1); }
    public int processingSpeed() { return data.get(GasCentEntity.DATA_PROCESSING_SPEED); }
    public int inputFill() { return data.get(GasCentEntity.DATA_INPUT_FILL); }
    public int outputFill() { return data.get(GasCentEntity.DATA_OUTPUT_FILL); }
    public PseudoFluidType inputType() { return PseudoFluidType.byId(data.get(GasCentEntity.DATA_INPUT_TYPE)); }
    public PseudoFluidType outputType() { return PseudoFluidType.byId(data.get(GasCentEntity.DATA_OUTPUT_TYPE)); }
    public boolean isProgressing() { return data.get(GasCentEntity.DATA_PROGRESSING) != 0; }
    public int tankTypeId() { return data.get(GasCentEntity.DATA_TANK_TYPE); }
    public long maxPower() { return GasCentEntity.MAX_POWER; }
    public int inputCapacity() { return GasCentEntity.PSEUDO_TANK_CAPACITY; }
    public int outputCapacity() { return GasCentEntity.PSEUDO_TANK_CAPACITY; }
    public int tankCapacity() { return GasCentEntity.TANK_CAPACITY; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code ContainerMachineGasCent.transferStackInSlot}, with the inert battery branch removed. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= GasCentEntity.SLOT_UPGRADE) {
            if (!this.moveItemStackTo(stack, GasCentEntity.SLOT_UPGRADE + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, GasCentEntity.SLOT_FLUID, GasCentEntity.SLOT_FLUID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(GasCentRegistration.UPGRADE_GC_SPEED.get())) {
            if (!this.moveItemStackTo(stack, GasCentEntity.SLOT_UPGRADE, GasCentEntity.SLOT_UPGRADE + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
