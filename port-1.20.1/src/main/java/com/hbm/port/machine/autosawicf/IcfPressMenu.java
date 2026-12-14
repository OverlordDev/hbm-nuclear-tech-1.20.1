package com.hbm.port.machine.autosawicf;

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
 * Port of {@code com.hbm.inventory.container.ContainerICFPress}. All eight machine slots keep the
 * original coordinates: empty pellet (98, 18), filled pellet (98, 54), muon (8, 18), empty muon
 * (8, 54), left fuel (62, 54), right fuel (134, 54), left identifier (62, 18), right identifier
 * (134, 18). Player inventory is the original 176 x 179 layout at (8, 97) and (8, 155).
 *
 * <p>{@code SlotTakeOnly} becomes a slot that refuses placement. The original shift-click routes
 * empty pellets to slot 0, identifiers to 6..7, muons to 2 and everything else to 4..5.</p>
 */
public class IcfPressMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public IcfPressMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(IcfPressEntity.INVENTORY_SIZE),
                new SimpleContainerData(IcfPressEntity.DATA_COUNT), null);
    }

    public IcfPressMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(IcfPressEntity.INVENTORY_SIZE),
                new SimpleContainerData(IcfPressEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public IcfPressMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable BlockPos pos) {
        super(AutosawIcfRegistration.ICF_PRESS_MENU.get(), id);
        Container target = container;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof IcfPressEntity press) target = press;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, IcfPressEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, IcfPressEntity.DATA_COUNT);

        addSlot(new Slot(target, IcfPressEntity.SLOT_PELLET_IN, 98, 18));
        addSlot(takeOnly(target, IcfPressEntity.SLOT_PELLET_OUT, 98, 54));
        addSlot(new Slot(target, IcfPressEntity.SLOT_MUON_IN, 8, 18));
        addSlot(takeOnly(target, IcfPressEntity.SLOT_MUON_OUT, 8, 54));
        addSlot(new Slot(target, IcfPressEntity.SLOT_FUEL_LEFT, 62, 54));
        addSlot(new Slot(target, IcfPressEntity.SLOT_FUEL_RIGHT, 134, 54));
        addSlot(new Slot(target, IcfPressEntity.SLOT_ID_LEFT, 62, 18));
        addSlot(new Slot(target, IcfPressEntity.SLOT_ID_RIGHT, 134, 18));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 97 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 155));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public int muon() { return this.data.get(IcfPressEntity.DATA_MUON); }
    public int tankFill(int tank) { return this.data.get(IcfPressEntity.DATA_TANK_FILL + tank); }
    public int tankType(int tank) { return this.data.get(IcfPressEntity.DATA_TANK_TYPE + tank); }
    public int tankCapacity() { return IcfPressEntity.TANK_CAPACITY; }
    public int maxMuon() { return IcfPressEntity.MAX_MUON; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof IcfPressEntity press ? press.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerICFPress.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < IcfPressEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, IcfPressEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (IcfPressEntity.emptyPelletItem() != null && stack.is(IcfPressEntity.emptyPelletItem())) {
            if (!this.moveItemStackTo(stack, IcfPressEntity.SLOT_PELLET_IN, IcfPressEntity.SLOT_PELLET_IN + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, IcfPressEntity.SLOT_ID_LEFT, IcfPressEntity.SLOT_ID_RIGHT + 1, false)) return ItemStack.EMPTY;
        } else if (IcfPressEntity.muonItem() != null && stack.is(IcfPressEntity.muonItem())) {
            if (!this.moveItemStackTo(stack, IcfPressEntity.SLOT_MUON_IN, IcfPressEntity.SLOT_MUON_IN + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, IcfPressEntity.SLOT_FUEL_LEFT, IcfPressEntity.SLOT_FUEL_RIGHT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
