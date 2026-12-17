package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerSILEX}: input (80, 12), fluid identifier
 * (8, 24), container in/out (26/44, 24), output (116, 90), the six queue slots at (134, 72) ..
 * (152, 108), player rows at (8, 140) and the hotbar at (8, 198). The four output slots are
 * take-only like the original {@code SlotCraftingOutput}; slot 3 is take-only like
 * {@code SlotTakeOnly}.
 */
public class SilexMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SilexMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SilexEntity.INVENTORY_SIZE),
                new SimpleContainerData(SilexEntity.DATA_COUNT));
    }

    public SilexMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(SilexRegistration.MACHINE_SILEX_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, SilexEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, SilexEntity.DATA_COUNT);

        addSlot(new Slot(container, SilexEntity.SLOT_INPUT, 80, 12));
        addSlot(new Slot(container, SilexEntity.SLOT_FLUID, 8, 24));
        addSlot(new Slot(container, SilexEntity.SLOT_CONTAINER_IN, 26, 24));
        addSlot(new Slot(container, SilexEntity.SLOT_CONTAINER_OUT, 44, 24) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(takeOnly(container, SilexEntity.SLOT_OUTPUT, 116, 90));
        addSlot(takeOnly(container, 5, 134, 72));
        addSlot(takeOnly(container, 6, 152, 72));
        addSlot(takeOnly(container, 7, 134, 90));
        addSlot(takeOnly(container, 8, 152, 90));
        addSlot(takeOnly(container, 9, 134, 108));
        addSlot(takeOnly(container, 10, 152, 108));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public int progress() { return data.get(SilexEntity.DATA_PROGRESS); }
    public int maxProgress() { return SilexEntity.PROCESS_TIME; }
    public int tankFill() { return data.get(SilexEntity.DATA_TANK_FILL); }
    public HbmFluid tankType() { return HbmFluids.fromId(data.get(SilexEntity.DATA_TANK_TYPE)); }
    public int currentFill() { return data.get(SilexEntity.DATA_CURRENT_FILL); }
    public int currentKind() { return data.get(SilexEntity.DATA_CURRENT_KIND); }
    public int currentId() { return data.get(SilexEntity.DATA_CURRENT_ID); }
    public int currentCapacity() { return SilexEntity.MAX_FILL; }
    public int tankCapacity() { return SilexEntity.TANK_CAPACITY; }
    public int modeOrdinal() { return data.get(SilexEntity.DATA_MODE); }
    /** Synced GUISILEX frame choice: row 118 when the tank fluid is PEROXIDE or has a SILEX conversion. */
    public boolean frameAccepted() { return data.get(SilexEntity.DATA_FRAME_ACCEPTED) != 0; }
    /** Frame sprite row at (7, 41), or -1 when the tank is empty (no frame in the original). */
    public int frameRow() {
        if (this.tankFill() <= 0) return -1;
        return this.frameAccepted() ? SilexDisplay.FRAME_V_ACCEPTED : SilexDisplay.FRAME_V_PLAIN;
    }

    /** The original {@code current.toStack().getDisplayName()} through the synced key id. */
    @Nullable public Component currentName() {
        int kind = this.currentKind();
        int id = data.get(SilexEntity.DATA_CURRENT_ID);
        if (kind == 2) return Component.translatable(HbmFluids.fromId(id).getUnlocalizedName());
        if (kind == 1) {
            Item item = BuiltInRegistries.ITEM.byId(id);
            if (item == null) return null;
            return new ItemStack(item).getHoverName();
        }
        return null;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code handleButtonPacket(value, 0)}: the void button. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || !(this.container instanceof SilexEntity silex)) return false;
        silex.voidContents();
        return true;
    }

    /** {@code ContainerSILEX.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= 10) {
            if (!this.moveItemStackTo(stack, 11, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, SilexEntity.SLOT_FLUID, SilexEntity.SLOT_FLUID + 1, false)) return ItemStack.EMPTY;
        } else if (com.hbm.port.fluid.container.FluidContainerSlots.canDrain(stack, this.tankType())) {
            if (!this.moveItemStackTo(stack, SilexEntity.SLOT_CONTAINER_IN, SilexEntity.SLOT_CONTAINER_IN + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, SilexEntity.SLOT_INPUT, SilexEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
