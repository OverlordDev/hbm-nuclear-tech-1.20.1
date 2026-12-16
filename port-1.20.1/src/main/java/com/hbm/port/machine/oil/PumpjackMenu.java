package com.hbm.port.machine.oil;

import com.hbm.port.machine.assembly.MachineUpgradeItem;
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
 * Port of {@code ContainerMachineOilWell}, shared by the pumpjack in the original. The seven
 * machine slots keep the original coordinates: battery at (8, 58), oil container in/out at
 * (94, 22)/(94, 58), gas container in/out at (130, 22)/(130, 58) and the two upgrade slots at
 * (156, 36)/(156, 54). Player inventory is the original 184 x 190 layout at (12, 108) and
 * (12, 166).
 *
 * <p>The machine inventory has eight slots like {@code super(8)} in the original; the seventh
 * upgrade slot is not part of the original container and is left unreachable, exactly as there.
 * Slots 5 and 6 accept upgrades and feed the UpgradeManagerNT (range 5-7, slot 7 unreachable
 * through this GUI exactly as in the original).</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 250,000 HE and 64,000 mB values are split
 * into low/high 16-bit words instead of being truncated.</p>
 */
public class PumpjackMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public PumpjackMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PumpjackEntity.INVENTORY_SIZE),
                new SimpleContainerData(PumpjackEntity.DATA_COUNT), null);
    }

    public PumpjackMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(PumpjackEntity.INVENTORY_SIZE),
                new SimpleContainerData(PumpjackEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public PumpjackMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private PumpjackMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(OilRegistration.MACHINE_PUMPJACK_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof PumpjackEntity pumpjack) target = pumpjack;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, PumpjackEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, PumpjackEntity.DATA_COUNT);

        addSlot(new Slot(target, 0, 8, 58));
        addSlot(new Slot(target, 1, 94, 22));
        addSlot(new Slot(target, 2, 94, 58) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, 3, 130, 22));
        addSlot(new Slot(target, 4, 130, 58) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, 5, 156, 36));
        addSlot(new Slot(target, 6, 156, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 12 + col * 18, 108 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 12 + col * 18, 166));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(PumpjackEntity.DATA_POWER_HIGH) << 16) | (data.get(PumpjackEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int oilFill() {
        return (data.get(PumpjackEntity.DATA_OIL_HIGH) << 16) | (data.get(PumpjackEntity.DATA_OIL_LOW) & 0xFFFF);
    }

    public int gasFill() {
        return (data.get(PumpjackEntity.DATA_GAS_HIGH) << 16) | (data.get(PumpjackEntity.DATA_GAS_LOW) & 0xFFFF);
    }

    public int oilCapacity() { return PumpjackEntity.TANK_CAPACITY; }
    public int gasCapacity() { return PumpjackEntity.TANK_CAPACITY; }
    public int indicator() { return data.get(PumpjackEntity.DATA_INDICATOR); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof PumpjackEntity pumpjack ? pumpjack.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < 7) {
            if (!this.moveItemStackTo(stack, 7, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, 5, 7, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 2, false)) {
            if (!this.moveItemStackTo(stack, 3, 4, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
