package com.hbm.port.block.legacy3;

import com.hbm.port.block.legacy3.Legacy3CustomMachines.MachineConfiguration;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerMachineCustom}: dynamic slots and ghost template slots. */
public class CustomMachineMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 26;
    final CustomMachineEntity machine;
    @Nullable final MachineConfiguration config;
    private final int[] clientData = new int[DATA_COUNT];
    final ContainerData data;

    public CustomMachineMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, clientMachine(inventory, buf));
    }

    private static CustomMachineEntity clientMachine(Inventory inventory, FriendlyByteBuf buf) {
        net.minecraft.core.BlockPos pos = buf.readBlockPos();
        String machineType = buf.readUtf();
        net.minecraft.world.level.block.entity.BlockEntity be = inventory.player.level().getBlockEntity(pos);
        CustomMachineEntity entity = be instanceof CustomMachineEntity m ? m : new CustomMachineEntity(pos,
                Legacy3Registration.CUSTOM_MACHINE.get().defaultBlockState());
        entity.machineType = machineType;
        if (entity.config == null && Legacy3CustomMachines.get(machineType) != null) entity.init();
        return entity;
    }

    public CustomMachineMenu(int id, Inventory inventory, CustomMachineEntity machine) {
        super(Legacy3Registration.CUSTOM_MACHINE_MENU.get(), id);
        this.machine = machine;
        this.config = machine.config;
        this.data = new ContainerData() {
            @Override public int get(int index) {
                if (CustomMachineMenu.this.machine.getLevel() != null && CustomMachineMenu.this.machine.getLevel().isClientSide) {
                    return CustomMachineMenu.this.clientData[index];
                }
                return CustomMachineMenu.this.serverData(index);
            }
            @Override public void set(int index, int value) {
                if (index >= 0 && index < DATA_COUNT) CustomMachineMenu.this.clientData[index] = value;
            }
            @Override public int getCount() { return DATA_COUNT; }
        };
        this.addDataSlots(this.data);
        MachineConfiguration cfg = this.config;
        // battery slot 0
        this.addSlot(new Slot(machine, 0, 150, 72));
        int fluidIns = cfg == null ? 0 : Math.min(cfg.fluidInCount, 3);
        for (int i = 0; i < fluidIns; i++) this.addSlot(new Slot(machine, 1 + i, 8 + 18 * i, 54));
        int itemIns = cfg == null ? 0 : Math.min(cfg.itemInCount, 6);
        for (int i = 0; i < itemIns; i++) {
            this.addSlot(new Slot(machine, 4 + i, 8 + 18 * (i % 3), 72 + 18 * (i / 3)));
        }
        for (int i = 0; i < itemIns; i++) {
            this.addSlot(new GhostSlot(machine, 10 + i, 8 + 18 * (i % 3), 108 + 18 * (i / 3)));
        }
        int itemOuts = cfg == null ? 0 : Math.min(cfg.itemOutCount, 6);
        for (int i = 0; i < itemOuts; i++) {
            this.addSlot(new Slot(machine, 16 + i, 78 + 18 * (i % 3), 72 + 18 * (i / 3)) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 232));
        }
    }

    private int serverData(int index) {
        if (index >= 8 && index < 17) {
            int i = (index - 8) / 3;
            int part = (index - 8) % 3;
            if (i >= this.machine.inputTanks.length) return 0;
            return part == 0 ? this.machine.inputTanks[i].getTankType().getId()
                    : part == 1 ? this.machine.inputTanks[i].getFill() : this.machine.inputTanks[i].getPressure();
        }
        if (index >= 17 && index < 26) {
            int i = (index - 17) / 3;
            int part = (index - 17) % 3;
            if (i >= this.machine.outputTanks.length) return 0;
            return part == 0 ? this.machine.outputTanks[i].getTankType().getId()
                    : part == 1 ? this.machine.outputTanks[i].getFill() : this.machine.outputTanks[i].getPressure();
        }
        return switch (index) {
            case 0 -> (int) (this.machine.power & 0xffffffffL);
            case 1 -> (int) (this.machine.power >>> 32);
            case 2 -> this.machine.progress;
            case 3 -> this.machine.maxProgress;
            case 4 -> this.machine.heat;
            case 5 -> this.machine.maxHeat;
            case 6 -> this.machine.flux;
            case 7 -> this.machine.structureOK ? 1 : 0;
            default -> 0;
        };
    }

    public long power() {
        long low = this.data.get(0) & 0xffffffffL;
        long high = (long) this.data.get(1) << 32;
        return high | low;
    }
    public int progress() { return this.data.get(2); }
    public int maxProgress() { return Math.max(this.data.get(3), 1); }
    public int heat() { return this.data.get(4); }
    public int maxHeat() { return this.data.get(5); }
    public int flux() { return this.data.get(6); }
    public boolean structureOK() { return this.data.get(7) != 0; }
    public int tankType(boolean input, int i) { return this.data.get((input ? 8 : 17) + 3 * i); }
    public int tankFill(boolean input, int i) { return this.data.get((input ? 8 : 17) + 3 * i + 1); }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        Slot slot = slotId >= 0 && slotId < this.slots.size() ? this.slots.get(slotId) : null;
        if (slot instanceof GhostSlot ghost) {
            int containerSlot = slot.getContainerSlot();
            if (button == 1 && type == ClickType.PICKUP && slot.hasItem()) {
                this.machine.matcher.nextMode(player.level(), slot.getItem(), containerSlot - 10);
            } else if (type == ClickType.PICKUP) {
                ItemStack held = this.getCarried();
                ItemStack copy = held.isEmpty() ? ItemStack.EMPTY : held.copyWithCount(1);
                this.machine.setItem(containerSlot, copy);
                this.machine.matcher.initPatternSmart(player.level(), copy, containerSlot - 10);
            }
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override public boolean stillValid(Player player) {
        return !this.machine.isRemoved() && player.distanceToSqr(this.machine.getBlockPos().getCenter()) <= 144D;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    /** Original {@code SlotPattern}: one-item ghost slot that cannot be picked up. */
    static class GhostSlot extends Slot {
        GhostSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return false; }
        @Override public int getMaxStackSize() { return 1; }
    }
}
