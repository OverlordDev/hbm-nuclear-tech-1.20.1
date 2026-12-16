package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineCyclotron}. The twelve machine slots
 * keep the original coordinates: particles (11, 18/36/54), targets (101, 18/36/54), outputs (131,
 * 18/36/54), battery (168, 83) and the two upgrades (60, 81)/(78, 81). The player inventory uses
 * the original 190 x 215 layout at (15, 133) and (15, 191).
 *
 * <p>{@code SlotCraftingOutput} becomes a take-only slot and {@code SlotUpgrade} becomes a slot that
 * accepts {@link MachineUpgradeItem} only, exactly like the originals. The battery slot keeps the
 * original {@code isItemValidForSlot} answer, which was false for every item because the cyclotron's
 * override never returns true for slot 9.</p>
 */
public class CyclotronMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = CyclotronEntity.INVENTORY_SIZE;
    public static final int PLAYER_SLOTS = 36;

    private final Container container;
    private final ContainerData data;

    public CyclotronMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(CyclotronEntity.DATA_COUNT));
    }

    public CyclotronMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(CyclotronRegistration.MACHINE_CYCLOTRON_MENU.get(), id);
        checkContainerSize(container, MACHINE_SLOTS);
        checkContainerDataCount(data, CyclotronEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int i = 0; i < 3; i++) {
            int slot = CyclotronEntity.SLOT_PARTICLE + i;
            addSlot(new Slot(container, slot, 11, 18 + i * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
            });
        }
        for (int i = 0; i < 3; i++) {
            int slot = CyclotronEntity.SLOT_TARGET + i;
            addSlot(new Slot(container, slot, 101, 18 + i * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
            });
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(container, CyclotronEntity.SLOT_OUTPUT + i, 131, 18 + i * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(container, CyclotronEntity.SLOT_BATTERY, 168, 83) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        for (int i = 0; i < 2; i++) {
            int slot = CyclotronEntity.SLOT_UPGRADE + i;
            addSlot(new Slot(container, slot, 60 + i * 18, 81) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 15 + col * 18, 133 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 15 + col * 18, 191));
        addDataSlots(data);
    }

    /** 100,000,000 does not fit a sync short, so power is split into two 15-bit words. */
    public long power() { return ShortSync.join(data.get(CyclotronEntity.DATA_POWER_LOW), data.get(CyclotronEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return CyclotronEntity.MAX_POWER; }
    public int progressPermille() { return data.get(CyclotronEntity.DATA_PROGRESS); }
    public int tankFill(int tank) { return data.get(CyclotronEntity.DATA_TANK_FILL + tank); }
    public int tankTypeId(int tank) { return data.get(CyclotronEntity.DATA_TANK_TYPE + tank); }
    public int tankCapacity(int tank) { return CyclotronEntity.tankCapacity(tank); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /**
     * {@code transferStackInSlot}. The original compares {@code index <= 15} even though only slots
     * 0..11 are machine slots; the port uses the correct machine boundary and documents the fix.
     */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!moveItemStackTo(stack, CyclotronEntity.SLOT_UPGRADE, CyclotronEntity.SLOT_UPGRADE + 2, false)) return ItemStack.EMPTY;
        } else if (CyclotronRecipes.isParticle(stack)) {
            if (!moveItemStackTo(stack, CyclotronEntity.SLOT_PARTICLE, CyclotronEntity.SLOT_PARTICLE + 3, false)) return ItemStack.EMPTY;
        } else if (CyclotronRecipes.isTarget(stack)) {
            if (!moveItemStackTo(stack, CyclotronEntity.SLOT_TARGET, CyclotronEntity.SLOT_TARGET + 3, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
