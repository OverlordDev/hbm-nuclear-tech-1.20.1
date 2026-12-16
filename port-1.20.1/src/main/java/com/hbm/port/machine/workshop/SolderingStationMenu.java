package com.hbm.port.machine.workshop;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineSolderingStation}. The eleven machine
 * slots keep the original coordinates: six inputs at (17/35/53, 18 and 36), output (107, 27),
 * battery (152, 72), fluid identifier (17, 63) and the two upgrades (89/107, 63). The player
 * inventory uses the original 176 x 204 layout at (8, 122) and (8, 180).
 */
public class SolderingStationMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = SolderingStationEntity.INVENTORY_SIZE;

    private final Container container;
    private final ContainerData data;

    public SolderingStationMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SolderingStationEntity.INVENTORY_SIZE),
                new SimpleContainerData(SolderingStationEntity.DATA_COUNT), null);
    }

    public SolderingStationMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(SolderingStationEntity.INVENTORY_SIZE),
                new SimpleContainerData(SolderingStationEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public SolderingStationMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private SolderingStationMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(WorkshopRegistration.SOLDERING_STATION_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof SolderingStationEntity station) target = station;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, SolderingStationEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, SolderingStationEntity.DATA_COUNT);

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) addSlot(new Slot(target, row * 3 + col, 17 + col * 18, 18 + row * 18));
        }
        addSlot(new Slot(target, SolderingStationEntity.SLOT_OUTPUT, 107, 27) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, SolderingStationEntity.SLOT_BATTERY, 152, 72));
        addSlot(new Slot(target, SolderingStationEntity.SLOT_FLUID_ID, 17, 63));
        addSlot(upgradeSlot(target, SolderingStationEntity.SLOT_UPGRADE_SPEED, 89, 63));
        addSlot(upgradeSlot(target, SolderingStationEntity.SLOT_UPGRADE_POWER, 107, 63));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    /** {@code SlotUpgrade}: accepts machine upgrades only. */
    private static Slot upgradeSlot(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        };
    }

    public long power() { return ShortSync.join(this.data.get(SolderingStationEntity.DATA_POWER_LOW), this.data.get(SolderingStationEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(SolderingStationEntity.DATA_MAX_POWER_LOW), this.data.get(SolderingStationEntity.DATA_MAX_POWER_HIGH)); }
    public long consumption() { return ShortSync.join(this.data.get(SolderingStationEntity.DATA_CONSUMPTION_LOW), this.data.get(SolderingStationEntity.DATA_CONSUMPTION_HIGH)); }
    public int progress() { return this.data.get(SolderingStationEntity.DATA_PROGRESS); }
    public int processTime() { return Math.max(1, this.data.get(SolderingStationEntity.DATA_PROCESS_TIME)); }
    public int tankFill() { return this.data.get(SolderingStationEntity.DATA_TANK_FILL); }
    public int tankCapacity() { return SolderingStationEntity.TANK_CAPACITY; }
    public int tankTypeId() { return this.data.get(SolderingStationEntity.DATA_TANK_TYPE); }
    public boolean collisionPrevention() { return this.data.get(SolderingStationEntity.DATA_COLLISION) != 0; }
    /** Synced {@code GuiInfoContainer.getUpgradeInfo} lines for the (78, 67) info panel. */
    public List<String> upgradeInfoLines() {
        UpgradeType[] types = UpgradeType.values();
        int[] levels = new int[types.length];
        for (int i = 0; i < types.length; i++) levels[i] = this.data.get(SolderingStationEntity.DATA_UPGRADE_BASE + i);
        return IUpgradeInfoProvider.getUpgradeInfo(levels);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof SolderingStationEntity station ? station.stillValid(player) : this.container.stillValid(player);
    }

    /**
     * {@code transferStackInSlot}: machine slots out; upgrades into 9..10, fluid identifiers into
     * 8, then the original ingredient-pool routing into toppings 0..2, PCBs 3..4 and solder 5.
     * The original also routed {@code IBatteryItem} into slot 7; that API is not ported.
     */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, SolderingStationEntity.SLOT_UPGRADE_SPEED, SolderingStationEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, SolderingStationEntity.SLOT_FLUID_ID, SolderingStationEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (SolderingRecipes.matchesGroup(player.level(), SolderingRecipes.GROUP_TOPPINGS, stack)) {
            if (!this.moveItemStackTo(stack, SolderingStationEntity.SLOT_TOPPING_1, SolderingStationEntity.SLOT_TOPPING_3 + 1, false)) return ItemStack.EMPTY;
        } else if (SolderingRecipes.matchesGroup(player.level(), SolderingRecipes.GROUP_PCB, stack)) {
            if (!this.moveItemStackTo(stack, SolderingStationEntity.SLOT_PCB_1, SolderingStationEntity.SLOT_PCB_2 + 1, false)) return ItemStack.EMPTY;
        } else if (SolderingRecipes.matchesGroup(player.level(), SolderingRecipes.GROUP_SOLDER, stack)) {
            if (!this.moveItemStackTo(stack, SolderingStationEntity.SLOT_SOLDER, SolderingStationEntity.SLOT_SOLDER + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
