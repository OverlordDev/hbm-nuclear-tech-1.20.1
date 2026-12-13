package com.hbm.port.machine.utilmachines;

import com.hbm.port.machine.ShortSync;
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
 * Port of {@code com.hbm.inventory.container.ContainerFurnaceCombo}. The four machine slots keep the
 * original coordinates: input (26, 36), smelting output (89, 36), fluid container in (136, 18) and
 * emptied container out (136, 54). The player inventory is the original 176 x 186 layout at
 * (8, 104) and (8, 162).
 *
 * <p>The output slots are take-only, like {@code SlotSmelting}/{@code SlotCraftingOutput}; shift
 * clicking merges machine slots into the player inventory and everything else into the input slot,
 * exactly the original {@code transferStackInSlot}. Heat and the tank fill are split into 15-bit
 * halves because 1.20 container data travels as shorts.</p>
 */
public class CombinationOvenMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CombinationOvenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CombinationOvenEntity.INVENTORY_SIZE),
                new SimpleContainerData(CombinationOvenEntity.DATA_COUNT), null);
    }

    public CombinationOvenMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CombinationOvenEntity.INVENTORY_SIZE),
                new SimpleContainerData(CombinationOvenEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CombinationOvenMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CombinationOvenMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(UtilMachinesRegistration.FURNACE_COMBINATION_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CombinationOvenEntity oven) target = oven;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CombinationOvenEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CombinationOvenEntity.DATA_COUNT);

        addSlot(filtered(target, CombinationOvenEntity.SLOT_INPUT, 26, 36));
        addSlot(takeOnly(target, CombinationOvenEntity.SLOT_OUTPUT, 89, 36));
        addSlot(new Slot(target, CombinationOvenEntity.SLOT_FLUID_IN, 136, 18));
        addSlot(takeOnly(target, CombinationOvenEntity.SLOT_FLUID_OUT, 136, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    /** 1.20.1 {@code Slot.mayPlace} defaults to true, so the input slot re-asks the container. */
    private static Slot filtered(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
        };
    }

    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public int progress() { return data.get(CombinationOvenEntity.DATA_PROGRESS); }
    public int processTime() { return CombinationOvenEntity.PROCESS_TIME; }
    public int heat() { return ShortSync.join(data.get(CombinationOvenEntity.DATA_HEAT_LOW), data.get(CombinationOvenEntity.DATA_HEAT_HIGH)); }
    public int maxHeat() { return CombinationOvenEntity.MAX_HEAT; }
    public boolean isActive() { return data.get(CombinationOvenEntity.DATA_ACTIVE) != 0; }
    public int tankFill() { return data.get(CombinationOvenEntity.DATA_FILL); }
    public int tankCapacity() { return CombinationOvenEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(CombinationOvenEntity.DATA_TANK_TYPE); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CombinationOvenEntity oven ? oven.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, everything else into the input slot. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < CombinationOvenEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, CombinationOvenEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, CombinationOvenEntity.SLOT_INPUT, CombinationOvenEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
