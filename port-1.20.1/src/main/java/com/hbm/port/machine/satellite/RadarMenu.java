package com.hbm.port.machine.satellite;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import net.minecraft.server.level.ServerPlayer;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineRadarNT} with the original slot
 * coordinates: the eight linker slots at (26 + 18i, 17), the screen linker at (26, 44), the battery
 * at (152, 44); the player inventory starts at y 103/161 and the panel is 176 x 184.
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 100,000 HE buffer is split into two
 * 15-bit words ({@link ShortSync}) instead of being truncated. Button id 7 is the original
 * "switch view" button; ids 0..6 are the six scan/mode toggles and the map clear of
 * {@code receiveControl}.</p>
 */
public class RadarMenu extends AbstractContainerMenu {
    public static final int BUTTON_MISSILES = 0;
    public static final int BUTTON_SHELLS = 1;
    public static final int BUTTON_PLAYERS = 2;
    public static final int BUTTON_SMART = 3;
    public static final int BUTTON_RED = 4;
    public static final int BUTTON_MAP = 5;
    public static final int BUTTON_CLEAR = 6;
    public static final int BUTTON_TOGGLE_VIEW = 7;

    private final Container container;
    private final ContainerData data;

    public RadarMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RadarEntity.SLOT_COUNT), new SimpleContainerData(RadarEntity.DATA_COUNT));
    }

    public RadarMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(SatelliteRegistration.RADAR_MENU.get(), id);
        checkContainerSize(container, RadarEntity.SLOT_COUNT);
        checkContainerDataCount(data, RadarEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int i = 0; i < RadarEntity.LINKER_SLOTS; i++) {
            addSlot(new Slot(container, i, 26 + i * 18, 17) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof RadarLinkerItem; }
            });
        }
        addSlot(new Slot(container, RadarEntity.SLOT_LINKER, 26, 44) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof RadarLinkerItem; }
        });
        addSlot(new Slot(container, RadarEntity.SLOT_BATTERY, 152, 44) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 161));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(this.data.get(RadarEntity.DATA_POWER_LOW), this.data.get(RadarEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return RadarEntity.MAX_POWER; }
    public boolean scanMissiles() { return this.data.get(RadarEntity.DATA_SCAN_MISSILES) != 0; }
    public boolean scanShells() { return this.data.get(RadarEntity.DATA_SCAN_SHELLS) != 0; }
    public boolean scanPlayers() { return this.data.get(RadarEntity.DATA_SCAN_PLAYERS) != 0; }
    public boolean smartMode() { return this.data.get(RadarEntity.DATA_SMART) != 0; }
    public boolean redMode() { return this.data.get(RadarEntity.DATA_RED) != 0; }
    public boolean showMap() { return this.data.get(RadarEntity.DATA_SHOW_MAP) != 0; }
    public boolean jammed() { return this.data.get(RadarEntity.DATA_JAMMED) != 0; }
    public int range() { return this.data.get(RadarEntity.DATA_RANGE); }
    public int entryCount() { return this.data.get(RadarEntity.DATA_ENTRIES); }
    public Container radarContainer() { return this.container; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof RadarEntity radar) || !radar.stillValid(player)) return false;
        if (id == BUTTON_TOGGLE_VIEW) {
            if (player instanceof ServerPlayer serverPlayer) radar.openView(serverPlayer);
            return true;
        }
        return radar.handleButton(id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < RadarEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, RadarEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof RadarLinkerItem) {
            if (!this.moveItemStackTo(stack, RadarEntity.SLOT_LINKER, RadarEntity.SLOT_LINKER + 1, false)
                    && !this.moveItemStackTo(stack, 0, RadarEntity.LINKER_SLOTS, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, RadarEntity.LINKER_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
