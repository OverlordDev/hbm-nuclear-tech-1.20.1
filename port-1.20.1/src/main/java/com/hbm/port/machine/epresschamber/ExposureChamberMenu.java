package com.hbm.port.machine.epresschamber;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.ShortSync;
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
 * Port of {@code ContainerMachineExposureChamber}: 176 x 186, the capsule at (8, 18), the empty
 * capsule at (8, 54), the ingredient at (80, 36), the output at (116, 36), the battery at (152, 54)
 * and the two upgrade slots at (44, 54) and (62, 54), the player rows at (8, 104) and the hotbar at
 * (8, 162). The internal reference slot 1 has no menu slot in the original and has none here either.
 *
 * <p>{@code SlotTakeOnly} becomes a slot that cannot be filled by hand, {@code SlotCraftingOutput}
 * likewise, and the battery/upgrade filters are applied through {@code mayPlace}. The capsule and
 * ingredient slots keep the original dynamic {@code isItemValidForSlot} check by delegating to the
 * machine.</p>
 */
public class ExposureChamberMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ExposureChamberMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ExposureChamberEntity.INVENTORY_SIZE),
                new SimpleContainerData(ExposureChamberEntity.DATA_COUNT), null);
    }

    public ExposureChamberMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(ExposureChamberEntity.INVENTORY_SIZE),
                new SimpleContainerData(ExposureChamberEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public ExposureChamberMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private ExposureChamberMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(EPressChamberRegistration.EXPOSURE_CHAMBER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ExposureChamberEntity chamber) target = chamber;
        }
        this.container = target;
        this.data = data;
        final Container resolved = target;
        checkContainerSize(target, ExposureChamberEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ExposureChamberEntity.DATA_COUNT);

        addSlot(new Slot(target, ExposureChamberEntity.SLOT_PARTICLE, 8, 18) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !(resolved instanceof ExposureChamberEntity chamber)
                        || chamber.canPlaceItem(ExposureChamberEntity.SLOT_PARTICLE, stack);
            }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_CONTAINER, 8, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_INGREDIENT, 80, 36) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !(resolved instanceof ExposureChamberEntity chamber)
                        || chamber.canPlaceItem(ExposureChamberEntity.SLOT_INGREDIENT, stack);
            }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_OUTPUT, 116, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_BATTERY, 152, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_UPGRADE_A, 44, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        addSlot(new Slot(target, ExposureChamberEntity.SLOT_UPGRADE_B, 62, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 104 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 162));
        addDataSlots(data);
    }

    public boolean isOn() { return this.data.get(ExposureChamberEntity.DATA_ON) != 0; }
    public int progress() { return this.data.get(ExposureChamberEntity.DATA_PROGRESS); }
    public int processTime() { return this.data.get(ExposureChamberEntity.DATA_PROCESS_TIME); }
    public int consumption() { return this.data.get(ExposureChamberEntity.DATA_CONSUMPTION); }
    public int savedParticles() { return this.data.get(ExposureChamberEntity.DATA_PARTICLES); }
    public int maxParticles() { return ExposureChamberEntity.MAX_PARTICLES; }

    public long power() {
        return ShortSync.join(this.data.get(ExposureChamberEntity.DATA_POWER_LOW),
                this.data.get(ExposureChamberEntity.DATA_POWER_HIGH));
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ExposureChamberEntity chamber
                ? chamber.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerMachineExposureChamber.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= ExposureChamberEntity.SLOT_UPGRADE_B) {
            if (!this.moveItemStackTo(stack, ExposureChamberEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ExposureChamberEntity.SLOT_UPGRADE_A, ExposureChamberEntity.SLOT_UPGRADE_B + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof IBatteryItem) {
            if (!this.moveItemStackTo(stack, ExposureChamberEntity.SLOT_BATTERY, ExposureChamberEntity.SLOT_BATTERY + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, ExposureChamberEntity.SLOT_PARTICLE, ExposureChamberEntity.SLOT_INGREDIENT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
