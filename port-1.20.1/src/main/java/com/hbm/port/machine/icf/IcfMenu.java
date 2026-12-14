package com.hbm.port.machine.icf;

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
 * Port of {@code com.hbm.inventory.container.ContainerICF}. The twelve machine slots keep the
 * original coordinates: the five pellet inputs at x 80..152, y 18; the active pellet at
 * (116, 54); the five depleted outputs at x 80..152, y 90; the fluid identifier at (44, 90).
 * The player inventory is at (44, 140) and (44, 198), the original 248 x 222 layout.
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 64 bit laser, max-laser, heat and heatup
 * values are split into three 16 bit words each.</p>
 */
public class IcfMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public IcfMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(IcfReactorEntity.INVENTORY_SIZE),
                new SimpleContainerData(IcfReactorEntity.DATA_COUNT));
    }

    public IcfMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(IcfRegistration.ICF_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, IcfReactorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, IcfReactorEntity.DATA_COUNT);

        for (int i = 0; i < 5; i++) addSlot(new Slot(container, i, 80 + i * 18, 18));
        addSlot(new Slot(container, IcfReactorEntity.SLOT_ACTIVE, 116, 54));
        for (int i = 0; i < 5; i++) {
            addSlot(new Slot(container, IcfReactorEntity.SLOT_OUTPUT_FIRST + i, 80 + i * 18, 90) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addSlot(new Slot(container, IcfReactorEntity.SLOT_FLUID_ID, 44, 90));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 44 + col * 18, 140 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 44 + col * 18, 198));
        addDataSlots(data);
    }

    private long words(int low, int middle, int high) {
        return (this.data.get(low) & 0xFFFFL)
                | ((this.data.get(middle) & 0xFFFFL) << 16)
                | ((this.data.get(high) & 0xFFFFL) << 32);
    }

    public long laser() {
        return words(IcfReactorEntity.DATA_LASER_0, IcfReactorEntity.DATA_LASER_1, IcfReactorEntity.DATA_LASER_2);
    }

    public long maxLaser() {
        return words(IcfReactorEntity.DATA_MAX_LASER_0, IcfReactorEntity.DATA_MAX_LASER_1, IcfReactorEntity.DATA_MAX_LASER_2);
    }

    public long heat() {
        return words(IcfReactorEntity.DATA_HEAT_0, IcfReactorEntity.DATA_HEAT_1, IcfReactorEntity.DATA_HEAT_2);
    }

    public long heatup() {
        return words(IcfReactorEntity.DATA_HEATUP_0, IcfReactorEntity.DATA_HEATUP_1, IcfReactorEntity.DATA_HEATUP_2);
    }

    private int twoWords(int low, int high) {
        return (this.data.get(low) & 0xFFFF) | ((this.data.get(high) & 0xFFFF) << 16);
    }

    public int tankFill(int index) {
        return switch (index) {
            case 0 -> twoWords(IcfReactorEntity.DATA_TANK0_FILL_0, IcfReactorEntity.DATA_TANK0_FILL_1);
            case 1 -> twoWords(IcfReactorEntity.DATA_TANK1_FILL_0, IcfReactorEntity.DATA_TANK1_FILL_1);
            default -> twoWords(IcfReactorEntity.DATA_TANK2_FILL_0, IcfReactorEntity.DATA_TANK2_FILL_1);
        };
    }

    public int tankType(int index) {
        return switch (index) {
            case 0 -> this.data.get(IcfReactorEntity.DATA_TANK0_TYPE);
            case 1 -> this.data.get(IcfReactorEntity.DATA_TANK1_TYPE);
            default -> this.data.get(IcfReactorEntity.DATA_TANK2_TYPE);
        };
    }

    public int tankCapacity(int index) {
        return switch (index) {
            case 0 -> IcfReactorEntity.SODIUM_CAPACITY;
            case 1 -> IcfReactorEntity.HOT_SODIUM_CAPACITY;
            default -> IcfReactorEntity.STELLAR_FLUX_CAPACITY;
        };
    }

    public int consumption() {
        return this.data.get(IcfReactorEntity.DATA_CONSUMPTION);
    }

    public int output() {
        return this.data.get(IcfReactorEntity.DATA_OUTPUT);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container instanceof IcfReactorEntity reactor ? reactor.stillValid(player) : this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= IcfReactorEntity.SLOT_FLUID_ID) {
            if (!this.moveItemStackTo(stack, IcfReactorEntity.SLOT_FLUID_ID + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, IcfReactorEntity.SLOT_FLUID_ID, IcfReactorEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, IcfReactorEntity.SLOT_ACTIVE, IcfReactorEntity.SLOT_ACTIVE + 1, false)
                    && !this.moveItemStackTo(stack, IcfReactorEntity.SLOT_PELLET_FIRST, IcfReactorEntity.SLOT_ACTIVE, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
