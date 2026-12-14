package com.hbm.port.machine.mininglaser;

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
 * Port of {@code com.hbm.inventory.container.ContainerMiningLaser}. The 30 machine slots keep the
 * original coordinates: battery (8, 108), upgrades (98 + j * 18, 18 + i * 18) for 2 x 4, outputs
 * (44 + j * 18, 72 + i * 18) for 3 x 7. The player inventory is the original 176 x 222 layout at
 * (8, 140) with the hotbar at (8, 198).
 *
 * <p>The original {@code Slot.isItemValid} path returned false for the battery and output slots
 * because {@code TileEntityMachineBase.isItemValidForSlot} is false; that quirk is kept. Upgrade
 * slots use the original {@code SlotUpgrade} rule, i.e. a {@link MachineUpgradeItem}. The on/off
 * button is the original {@code AuxButtonPacket} toggle, carried by
 * {@link AbstractContainerMenu#clickMenuButton}.</p>
 */
public class MiningLaserMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = MiningLaserEntity.INVENTORY_SIZE;
    public static final int PLAYER_SLOTS = 36;
    public static final int BUTTON_TOGGLE = 0;

    private final Container container;
    private final ContainerData data;

    public MiningLaserMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(MiningLaserEntity.DATA_COUNT));
    }

    public MiningLaserMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(MiningLaserRegistration.MINING_LASER_MENU.get(), id);
        checkContainerSize(container, MACHINE_SLOTS);
        checkContainerDataCount(data, MiningLaserEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, MiningLaserEntity.SLOT_BATTERY, 8, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(MiningLaserEntity.SLOT_BATTERY, stack); }
        });
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 4; col++) {
                int slot = MiningLaserEntity.SLOT_UPGRADE + row * 4 + col;
                addSlot(new Slot(container, slot, 98 + col * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 7; col++) {
                addSlot(new Slot(container, MiningLaserEntity.SLOT_OUTPUT + row * 7 + col, 44 + col * 18, 72 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        addDataSlots(data);
    }

    /** 100,000,000 does not fit a sync short, so power is split into two 15-bit words. */
    public long power() { return ShortSync.join(data.get(MiningLaserEntity.DATA_POWER_LOW), data.get(MiningLaserEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return MiningLaserEntity.MAX_POWER; }
    public int progressPermille() { return data.get(MiningLaserEntity.DATA_PROGRESS); }
    public boolean isOn() { return data.get(MiningLaserEntity.DATA_ON) != 0; }
    public int tankFill() { return ShortSync.join(data.get(MiningLaserEntity.DATA_TANK_FILL_LOW), data.get(MiningLaserEntity.DATA_TANK_FILL_HIGH)); }
    public int tankTypeId() { return data.get(MiningLaserEntity.DATA_TANK_TYPE); }
    public int tankCapacity() { return MiningLaserEntity.TANK_CAPACITY; }
    public int laserWidth() { return data.get(MiningLaserEntity.DATA_WIDTH); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code AuxButtonPacket} handler for the on/off button. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_TOGGLE) return false;
        if (this.container instanceof MiningLaserEntity laser) {
            laser.toggle();
            return true;
        }
        return false;
    }

    /** {@code transferStackInSlot}: machine slots to the player, player items only into 0..8. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 9, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
