package com.hbm.port.machine.converters;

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

/**
 * Port of {@code com.hbm.inventory.container.ContainerFunnel}. The original coordinates are kept:
 * the nine inputs at {@code (8 + 18i, 18)}, the nine results at {@code (8 + 18i, 54)}, the player
 * inventory at {@code (8, 86)} and the hotbar at {@code (8, 144)}.
 *
 * <p>The results are take-only, like {@code SlotCraftingOutput}. Shift clicking moves machine slots
 * into the player inventory and player items into the nine inputs, exactly like
 * {@code transferStackInSlot}. The GUI mode button is {@code clickMenuButton(0)}, the 1.20.1
 * equivalent of the original {@code NBTControlPacket} with {@code toggle}.</p>
 */
public class MachineFunnelMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_MODE = 0;

    private final Container container;
    private final ContainerData data;

    public MachineFunnelMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MachineFunnelEntity.INVENTORY_SIZE),
                new SimpleContainerData(MachineFunnelEntity.DATA_COUNT));
    }

    public MachineFunnelMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(MachineFunnelEntity.INVENTORY_SIZE),
                new SimpleContainerData(MachineFunnelEntity.DATA_COUNT));
    }

    public MachineFunnelMenu(int id, Inventory inventory, Container fallback, ContainerData data) {
        super(ConverterRegistration.MACHINE_FUNNEL_MENU.get(), id);
        this.container = fallback;
        this.data = data;
        checkContainerSize(fallback, MachineFunnelEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, MachineFunnelEntity.DATA_COUNT);

        for (int i = 0; i < MachineFunnelEntity.INPUT_SLOTS; i++) {
            addSlot(new Slot(fallback, i, 8 + 18 * i, 18) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return fallback.canPlaceItem(this.getSlotIndex(), stack);
                }
            });
        }
        for (int i = 0; i < MachineFunnelEntity.INPUT_SLOTS; i++) {
            addSlot(new Slot(fallback, i + MachineFunnelEntity.OUTPUT_OFFSET, 8 + 18 * i, 54) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 86 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 144));
        addDataSlots(data);
    }

    /** The current funnel mode, synced through {@link ContainerData}. */
    public int mode() { return this.data.get(MachineFunnelEntity.DATA_MODE); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_CYCLE_MODE || !(this.container instanceof MachineFunnelEntity funnel)) return false;
        funnel.cycleMode();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof MachineFunnelEntity funnel ? funnel.stillValid(player)
                : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, player items into the inputs. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MachineFunnelEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, MachineFunnelEntity.INVENTORY_SIZE, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, MachineFunnelEntity.INPUT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
