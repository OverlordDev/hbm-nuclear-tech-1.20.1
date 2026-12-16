package com.hbm.port.machine.turret;

import com.hbm.port.machine.ShortSync;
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
 * Port of {@code ContainerTurretBase}: the chip slot at (98, 27), the 3x3 ammo grid at
 * (80..116, 63..99), the battery slot at (152, 99) and the original player inventory offsets.
 * The original GUI buttons (power and the four target flags) are sent through
 * {@link #clickMenuButton(Player, int)} with the original button ids 0..4.
 */
public class TurretMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 13;
    public static final int BUTTON_POWER = 0;
    public static final int BUTTON_PLAYERS = 1;
    public static final int BUTTON_ANIMALS = 2;
    public static final int BUTTON_MOBS = 3;
    public static final int BUTTON_MACHINES = 4;
    /** Original {@code handleButtonPacket(value, 5)}: cycles the artillery mode. */
    public static final int BUTTON_MODE = 5;

    private final Container container;
    private final ContainerData data;
    private final TurretEntity turret;

    public TurretMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(TurretEntity.SLOT_COUNT),
                new SimpleContainerData(DATA_COUNT), null);
    }

    public TurretMenu(int id, Inventory inventory, Container container, ContainerData data,
            TurretEntity turret) {
        super(TurretRegistration.TURRET_MENU.get(), id);
        checkContainerSize(container, TurretEntity.SLOT_COUNT);
        checkContainerDataCount(data, DATA_COUNT);
        this.container = container;
        this.data = data;
        this.turret = turret;

        this.addSlot(new Slot(container, TurretEntity.SLOT_CHIP, 98, 27));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, 1 + row * 3 + col, 80 + col * 18, 63 + row * 18));
            }
        }
        this.addSlot(new Slot(container, TurretEntity.SLOT_BATTERY, 152, 99));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
        this.addDataSlots(data);
    }

    /** Server-side menu for the turret that was clicked. */
    public static TurretMenu server(int id, Inventory inventory, TurretEntity turret) {
        return new TurretMenu(id, inventory, turret, turret.containerData(), turret);
    }

    public long power() { return ShortSync.join(this.data.get(0), this.data.get(1)); }
    public long maxPower() { return ShortSync.join(this.data.get(8), this.data.get(9)); }
    public boolean isOn() { return this.data.get(2) != 0; }
    public boolean targetPlayers() { return this.data.get(3) != 0; }
    public boolean targetAnimals() { return this.data.get(4) != 0; }
    public boolean targetMobs() { return this.data.get(5) != 0; }
    public boolean targetMachines() { return this.data.get(6) != 0; }
    /** Index into the port's turret texture list, for the client screen. */
    public int textureIndex() { return this.data.get(7); }
    /** Current artillery mode index; 0 for every turret without modes. */
    public int mode() { return this.data.get(10); }
    /** Fritz diesel tank fill (0 for other turrets). */
    public int tankFill() { return this.data.get(11); }
    /** Fritz tank fluid id (0 for other turrets). */
    public int tankTypeId() { return this.data.get(12); }

    /** Original {@code GUI} button packets: toggles the matching turret flag. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.turret == null) return false;
        switch (id) {
            case BUTTON_POWER -> this.turret.isOn = !this.turret.isOn;
            case BUTTON_PLAYERS -> this.turret.targetPlayers = !this.turret.targetPlayers;
            case BUTTON_ANIMALS -> this.turret.targetAnimals = !this.turret.targetAnimals;
            case BUTTON_MOBS -> this.turret.targetMobs = !this.turret.targetMobs;
            case BUTTON_MACHINES -> this.turret.targetMachines = !this.turret.targetMachines;
            case BUTTON_MODE -> {
                if (!(this.turret instanceof TurretArtilleryEntity artillery)) return false;
                artillery.cycleMode(this.turret instanceof TurretHimarsEntity
                        ? TurretHimarsEntity.MODE_MANUAL : TurretArtilleryEntity.MODE_MANUAL);
            }
            default -> {
                return false;
            }
        }
        this.turret.setChanged();
        this.broadcastChanges();
        return true;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** Original {@code ContainerTurretBase.transferStackInSlot}: chip to slot 0, the rest to 1..10. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < TurretEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, TurretEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (!this.moveItemStackTo(stack, TurretEntity.SLOT_CHIP, TurretEntity.SLOT_BATTERY + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
