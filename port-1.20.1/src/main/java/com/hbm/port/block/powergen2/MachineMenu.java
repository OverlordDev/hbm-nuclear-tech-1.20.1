package com.hbm.port.block.powergen2;

import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

final class MachineMenu extends AbstractContainerMenu {
    interface Owner extends MenuProvider, IFluidStandardTransceiver {
        SimpleContainer items();
        default String[] keys() { return this instanceof GasTurbine ? new String[]{"gas", "lube", "water", "densesteam"} : new String[]{"0", "1"}; }
        default void saveSlots(CompoundTag tag) {
            ContainerHelper.saveAllItems(tag, contents());
            String[] keys = keys();
            for (int i = 0; i < keys.length; i++) getAllTanks()[i].writeToNBT(tag, keys[i]);
        }
        default NonNullList<ItemStack> contents() {
            NonNullList<ItemStack> list = NonNullList.create();
            for (int i = 0; i < items().getContainerSize(); i++) list.add(items().getItem(i));
            return list;
        }
        default void loadSlots(CompoundTag tag) {
            var list = NonNullList.withSize(items().getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, list);
            for (int i = 0; i < list.size(); i++) items().setItem(i, list.get(i));
            String[] keys = keys();
            for (int i = 0; i < keys.length; i++) getAllTanks()[i].readFromNBT(tag, keys[i]);
        }
        @Override default Component getDisplayName() {
            return Component.translatable(this instanceof GasTurbine ? "container.hbm.turbinegas" : "container.hbm.heaterHeatex");
        }
        @Override default AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
            return new MachineMenu(id, inv, this instanceof GasTurbine ? Machine.GAS : Machine.HEATER, this);
        }
    }

    final boolean gas;
    private final Owner owner;
    private final ContainerData data;
    private int pending;

    MachineMenu(int id, Inventory inv, Machine kind) { this(id, inv, kind, null); }
    private MachineMenu(int id, Inventory inv, Machine kind, Owner owner) {
        super((kind == Machine.GAS ? Powergen2Registration.GAS_MENU : Powergen2Registration.HEATER_MENU).get(), id);
        this.owner = owner;
        gas = kind == Machine.GAS;
        SimpleContainer slots = owner == null ? new SimpleContainer(gas ? 2 : 1) : owner.items();
        if (gas) addSlot(new Slot(slots, 0, 8, 109));
        addSlot(new Slot(slots, gas ? 1 : 0, gas ? 36 : 80, gas ? 17 : 72));
        int top = gas ? 141 : 122;
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 8 + i % 9 * 18, top + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, top + 58));
        data = owner == null ? new SimpleContainerData(32) : new ContainerData() {
            @Override public int get(int i) { return field(i / 2) >>> (16 * (i % 2)) & 65535; }
            @Override public void set(int i, int value) { }
            @Override public int getCount() { return 32; }
        };
        addDataSlots(data);
    }

    private int field(int i) {
        HbmFluidTank[] tanks = owner.getAllTanks();
        if (i < 8) return i / 2 >= tanks.length ? 0 : i % 2 == 0 ? tanks[i / 2].getFill() : tanks[i / 2].getTankType().getId();
        if (owner instanceof HeatExchanger heater) return i == 8 ? heater.amount : i == 9 ? heater.delay : 0;
        GasTurbine turbine = (GasTurbine) owner;
        return switch (i) {
            case 8 -> (int) turbine.power;
            case 9 -> turbine.slider;
            case 10 -> turbine.auto ? 1 : 0;
            case 11 -> turbine.state;
            case 12 -> turbine.temp;
            case 13 -> turbine.rpm;
            case 14 -> turbine.output;
            default -> turbine.counter;
        };
    }

    int value(int i) { return data.get(2 * i) & 65535 | data.get(2 * i + 1) << 16; }
    @Override public boolean stillValid(Player player) {
        return owner == null || Container.stillValidBlockEntity((BlockEntity) owner, player, gas ? 25 : 16);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || button < 0) return false;
        if (owner instanceof GasTurbine turbine) {
            if (button == 61 && turbine.state == 0 && turbine.counter == 0) turbine.state = -1;
            else if (turbine.state != 1) return false;
            else if (button == 61) turbine.state = 0;
            else if (button == 62) turbine.auto = !turbine.auto;
            else if (button <= 60) {
                turbine.slider = button;
                turbine.auto = false;
            } else return false;
            turbine.setChanged();
            return true;
        }
        if (owner instanceof HeatExchanger heater) {
            // Vanilla button IDs are signed bytes. Accumulate decimal digits until commit.
            if (button == 10) pending = 0;
            else if (button < 10 && pending < 10000) pending = pending * 10 + button;
            else if (button == 11) heater.configure(pending, heater.delay);
            else if (button == 12) heater.configure(heater.amount, pending);
            else return false;
            return true;
        }
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem(), original = stack.copy();
        int size = gas ? 2 : 1;
        int target = stack.getItem() instanceof ItemFluidIdentifier ? size - 1 : 0;
        if (index < size ? !moveItemStackTo(stack, size, slots.size(), true) : !moveItemStackTo(stack, target, target + 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
