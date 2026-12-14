package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerRadiolysis}. The fifteen machine slots keep
 * the original coordinates on the 230 x 166 GUI: the ten RTG slots in two columns at x 188/206 and
 * y 8..80, the fluid identifier pair at (34, 17)/(34, 53), the sterilization pair at
 * (148, 17)/(148, 53), the battery at (8, 53), the player rows at (8, 84) and the hotbar at
 * (8, 142). {@code transferStackInSlot} sends every machine slot to the player inventory and every
 * player slot back into the machine.
 *
 * <p>{@code SlotTakeOnly} becomes a slot whose {@code mayPlace} is always false. The GUI applies the
 * per-slot type filters (pellets, identifier, battery) that {@code isItemValidForSlot} describes for
 * automation; the original plain slots accepted anything by hand. Power is a long and is split into
 * two 15-bit words by {@link ShortSync}.</p>
 */
public class RadiolysisMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public RadiolysisMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RadiolysisEntity.INVENTORY_SIZE),
                new SimpleContainerData(RadiolysisEntity.DATA_COUNT), null);
    }

    public RadiolysisMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(RadiolysisEntity.INVENTORY_SIZE),
                new SimpleContainerData(RadiolysisEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public RadiolysisMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private RadiolysisMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(SlopperRadiolysisRegistration.RADIOLYSIS_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof RadiolysisEntity radiolysis) target = radiolysis;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, RadiolysisEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, RadiolysisEntity.DATA_COUNT);

        for (int column = 0; column < 2; column++) {
            for (int row = 0; row < 5; row++) {
                addSlot(new Slot(target, row + column * 5, 188 + column * 18, 8 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof RtgPelletItem; }
                });
            }
        }
        addSlot(new Slot(target, RadiolysisEntity.SLOT_FLUID_ID_IN, 34, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        addSlot(new Slot(target, RadiolysisEntity.SLOT_FLUID_ID_OUT, 34, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, RadiolysisEntity.SLOT_STERILIZE_IN, 148, 17));
        addSlot(new Slot(target, RadiolysisEntity.SLOT_STERILIZE_OUT, 148, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, RadiolysisEntity.SLOT_BATTERY, 8, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(this.data.get(RadiolysisEntity.DATA_POWER_LOW), this.data.get(RadiolysisEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return RadiolysisEntity.MAX_POWER; }
    public int heat() { return this.data.get(RadiolysisEntity.DATA_HEAT); }
    public int tankFill(int tank) { return this.data.get(RadiolysisEntity.DATA_TANK_FILL + tank); }
    public int tankCapacity(int tank) { return RadiolysisEntity.TANK_CAPACITY; }
    public int tankTypeId(int tank) { return this.data.get(RadiolysisEntity.DATA_TANK_TYPE + tank); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof RadiolysisEntity radiolysis ? radiolysis.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerRadiolysis.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= RadiolysisEntity.SLOT_BATTERY) {
            if (!this.moveItemStackTo(stack, RadiolysisEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, RadiolysisEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
