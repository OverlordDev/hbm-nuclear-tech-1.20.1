package com.hbm.port.machine.pyrocoker;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineCoker}. The two machine slots keep the
 * original coordinates: input/fluid ID (35, 72) and the coke output (97, 27). The player inventory
 * uses the original 176 x 204 layout at (8, 122) and (8, 180).
 *
 * <p>The original routes only fluid identifiers from the player inventory into slot 0 and refuses
 * every other item, so the port does the same; slot 1 is a {@code SlotCraftingOutput}.</p>
 */
public class CokerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CokerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CokerEntity.INVENTORY_SIZE),
                new SimpleContainerData(CokerEntity.DATA_COUNT), null);
    }

    public CokerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CokerEntity.INVENTORY_SIZE),
                new SimpleContainerData(CokerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CokerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CokerMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(PyroCokerRegistration.MACHINE_COKER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CokerEntity coker) target = coker;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CokerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CokerEntity.DATA_COUNT);

        addSlot(new Slot(target, CokerEntity.SLOT_INPUT, 35, 72));
        addSlot(takeOnly(target, CokerEntity.SLOT_OUTPUT, 97, 27));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    /** {@code SlotCraftingOutput}: the output slot refuses placement. */
    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public int progress() { return data.get(CokerEntity.DATA_PROGRESS); }
    public int processTime() { return CokerEntity.PROCESS_TIME; }
    public int heat() { return ShortSync.join(data.get(CokerEntity.DATA_HEAT_LOW), data.get(CokerEntity.DATA_HEAT_HIGH)); }
    public int maxHeat() { return CokerEntity.MAX_HEAT; }
    public boolean isActive() { return data.get(CokerEntity.DATA_ACTIVE) != 0; }

    public int tankFill(int tank) {
        int base = tank == 0 ? CokerEntity.DATA_IN_FILL_LOW : CokerEntity.DATA_OUT_FILL_LOW;
        return ShortSync.join(data.get(base), data.get(base + 1));
    }

    public int tankCapacity(int tank) {
        return tank == 0 ? CokerEntity.INPUT_TANK_CAPACITY : CokerEntity.OUTPUT_TANK_CAPACITY;
    }

    public int tankTypeId(int tank) {
        return data.get(tank == 0 ? CokerEntity.DATA_IN_TYPE : CokerEntity.DATA_OUT_TYPE);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CokerEntity coker ? coker.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, fluid identifiers into slot 0, nothing else. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < CokerEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, CokerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, CokerEntity.SLOT_INPUT, CokerEntity.SLOT_INPUT + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
