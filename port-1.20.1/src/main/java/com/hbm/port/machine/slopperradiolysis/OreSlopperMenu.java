package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerOreSlopper}. The eleven machine slots keep the
 * original coordinates on the 176 x 204 GUI: battery (8, 72), fluid identifier (26, 72), bedrock ore
 * input (71, 27), the six outputs at (134/152, 18/36/54), the two upgrades (62/80, 72), the player
 * rows at (8, 122) and the hotbar at (8, 180). {@code transferStackInSlot} routes batteries,
 * identifiers, upgrades and bedrock ore to their original slots and refuses everything else.
 *
 * <p>The original container used plain {@link Slot}s for every machine slot, so the GUI itself
 * accepted any item and only automation was filtered by {@code isItemValidForSlot}. The port keeps
 * the per-slot type filters (battery, identifier, upgrade, output take-only) because that is what
 * those slots are for; {@link OreSlopperEntity#canPlaceItem} still exposes the original automation
 * rule. Power and consumption are longs, so {@link ContainerData} carries them as two 15-bit words
 * through {@link ShortSync}.</p>
 */
public class OreSlopperMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public OreSlopperMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(OreSlopperEntity.INVENTORY_SIZE),
                new SimpleContainerData(OreSlopperEntity.DATA_COUNT), null);
    }

    public OreSlopperMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(OreSlopperEntity.INVENTORY_SIZE),
                new SimpleContainerData(OreSlopperEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public OreSlopperMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private OreSlopperMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(SlopperRadiolysisRegistration.ORE_SLOPPER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof OreSlopperEntity slopper) target = slopper;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, OreSlopperEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, OreSlopperEntity.DATA_COUNT);

        addSlot(new Slot(target, OreSlopperEntity.SLOT_BATTERY, 8, 72) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof IBatteryItem || stack.getItem() instanceof ItemBatteryCreative;
            }
        });
        addSlot(new Slot(target, OreSlopperEntity.SLOT_FLUID_ID, 26, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        addSlot(new Slot(target, OreSlopperEntity.SLOT_INPUT, 71, 27) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() == SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get();
            }
        });
        for (int i = 0; i < 6; i++) {
            addSlot(new Slot(target, OreSlopperEntity.SLOT_OUTPUT_FIRST + i, 134 + (i % 2) * 18, 18 + (i / 2) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(target, OreSlopperEntity.SLOT_UPGRADE_A, 62, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        addSlot(new Slot(target, OreSlopperEntity.SLOT_UPGRADE_B, 80, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(this.data.get(OreSlopperEntity.DATA_POWER_LOW), this.data.get(OreSlopperEntity.DATA_POWER_HIGH)); }
    public long consumption() { return ShortSync.join(this.data.get(OreSlopperEntity.DATA_CONSUMPTION_LOW), this.data.get(OreSlopperEntity.DATA_CONSUMPTION_HIGH)); }
    public int progressPermille() { return this.data.get(OreSlopperEntity.DATA_PROGRESS); }
    public boolean processing() { return this.data.get(OreSlopperEntity.DATA_PROCESSING) != 0; }
    public int tankFill(int tank) { return this.data.get(OreSlopperEntity.DATA_TANK_FILL + tank); }
    public int tankCapacity(int tank) { return OreSlopperEntity.TANK_CAPACITY; }
    public int tankTypeId(int tank) { return this.data.get(OreSlopperEntity.DATA_TANK_TYPE + tank); }
    public long maxPower() { return OreSlopperEntity.MAX_POWER; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof OreSlopperEntity slopper ? slopper.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerOreSlopper.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= OreSlopperEntity.SLOT_UPGRADE_B) {
            if (!this.moveItemStackTo(stack, OreSlopperEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() == SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get()) {
            if (!this.moveItemStackTo(stack, OreSlopperEntity.SLOT_INPUT, OreSlopperEntity.SLOT_INPUT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, OreSlopperEntity.SLOT_UPGRADE_A, OreSlopperEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, OreSlopperEntity.SLOT_FLUID_ID, OreSlopperEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof IBatteryItem || stack.getItem() instanceof ItemBatteryCreative) {
            if (!this.moveItemStackTo(stack, OreSlopperEntity.SLOT_BATTERY, OreSlopperEntity.SLOT_BATTERY + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
