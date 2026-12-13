package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.BlueprintItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineAssemblyFactory}. The 60 machine slots
 * keep the original coordinates: battery (234, 112), the three upgrades at (214, 149/167/185), and
 * per module the template (25/134, 54/110), twelve inputs in a 6 x 2 grid of 16 px starting at
 * (7/116, 20/76) and the output at (87/196, 54/110). The player inventory uses the original
 * 256 x 240 layout at (33, 158) and (33, 216).
 *
 * <p>The original uses {@code SlotNonRetarded} for the machine slots and
 * {@code SlotCraftingOutput} for the four outputs, so manual placement is allowed in the former and
 * refused in the latter; the port keeps exactly that split.</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so power and maxPower are split into 15-bit words
 * with {@link ShortSync}; the 4,000 mB fills and the permille progress fit a short directly.</p>
 */
public class AssemblyFactoryMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AssemblyFactoryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(AssemblyFactoryEntity.INVENTORY_SIZE),
                new SimpleContainerData(AssemblyFactoryEntity.DATA_COUNT), null);
    }

    public AssemblyFactoryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(AssemblyFactoryEntity.INVENTORY_SIZE),
                new SimpleContainerData(AssemblyFactoryEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public AssemblyFactoryMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private AssemblyFactoryMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof AssemblyFactoryEntity factory) target = factory;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, AssemblyFactoryEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, AssemblyFactoryEntity.DATA_COUNT);

        addSlot(new Slot(target, AssemblyFactoryEntity.SLOT_BATTERY, 234, 112));
        for (int i = 0; i < AssemblyFactoryEntity.UPGRADE_SLOTS; i++) {
            addSlot(validated(target, AssemblyFactoryEntity.SLOT_UPGRADE + i, 214, 149 + i * 18));
        }

        for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT; module++) {
            int base = AssemblyFactoryEntity.SLOT_TEMPLATE + module * AssemblyFactoryEntity.MODULE_SLOTS;
            int x = 25 + (module % 2) * 109;
            int y = 54 + (module / 2) * 56;
            addSlot(validated(target, base, x, y));
            for (int row = 0; row < 2; row++) {
                for (int column = 0; column < 6; column++) {
                    addSlot(validated(target, base + 1 + column + row * 6,
                            7 + (module % 2) * 109 + column * 16, 20 + (module / 2) * 56 + row * 16));
                }
            }
            addSlot(new Slot(target, base + 13, 87 + (module % 2) * 109, y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 33 + column * 18, 158 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 33 + column * 18, 216));
        addDataSlots(data);
    }

    private Slot validated(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
        };
    }

    public long power() { return ShortSync.join(this.data.get(AssemblyFactoryEntity.DATA_POWER_LOW), this.data.get(AssemblyFactoryEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(AssemblyFactoryEntity.DATA_MAX_POWER_LOW), this.data.get(AssemblyFactoryEntity.DATA_MAX_POWER_HIGH)); }
    public int moduleProgress(int module) { return this.data.get(AssemblyFactoryEntity.DATA_MODULE_PROGRESS + module); }
    public boolean moduleActive(int module) { return this.data.get(AssemblyFactoryEntity.DATA_MODULE_ACTIVE + module) != 0; }
    public int moduleRecipeIndex(int module) { return this.data.get(AssemblyFactoryEntity.DATA_MODULE_RECIPE + module); }
    public int moduleRecipeCount(int module) { return this.data.get(AssemblyFactoryEntity.DATA_MODULE_RECIPES + module); }
    public int inputFill(int module) { return this.data.get(AssemblyFactoryEntity.DATA_INPUT_FILL + module); }
    public int inputType(int module) { return this.data.get(AssemblyFactoryEntity.DATA_INPUT_TYPE + module); }
    public int outputFill(int module) { return this.data.get(AssemblyFactoryEntity.DATA_OUTPUT_FILL + module); }
    public int outputType(int module) { return this.data.get(AssemblyFactoryEntity.DATA_OUTPUT_TYPE + module); }
    public int waterFill() { return this.data.get(AssemblyFactoryEntity.DATA_WATER); }
    public int steamFill() { return this.data.get(AssemblyFactoryEntity.DATA_STEAM); }
    public boolean canCool() { return this.data.get(AssemblyFactoryEntity.DATA_CAN_COOL) != 0; }
    public int rawData(int index) { return this.data.get(index); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof AssemblyFactoryEntity factory ? factory.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, blueprints/upgrades/inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < AssemblyFactoryEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, AssemblyFactoryEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BlueprintItem) {
            boolean moved = false;
            for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT && !moved; module++) {
                int template = AssemblyFactoryEntity.SLOT_TEMPLATE + module * AssemblyFactoryEntity.MODULE_SLOTS;
                moved = this.moveItemStackTo(stack, template, template + 1, false);
            }
            if (!moved) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, AssemblyFactoryEntity.SLOT_UPGRADE, AssemblyFactoryEntity.SLOT_UPGRADE + AssemblyFactoryEntity.UPGRADE_SLOTS, false)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int module = 0; module < AssemblyFactoryEntity.MODULE_COUNT && !moved; module++) {
                int from = AssemblyFactoryEntity.SLOT_INPUT + module * AssemblyFactoryEntity.MODULE_SLOTS;
                moved = this.moveItemStackTo(stack, from, from + AssemblyFactoryEntity.INPUT_COUNT, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Module selector buttons: even ids cycle forward, odd ids backwards. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= AssemblyFactoryEntity.MODULE_COUNT * 2) return false;
        if (this.container instanceof AssemblyFactoryEntity factory) factory.cycleRecipe(id / 2, id % 2 == 0 ? 1 : -1);
        return true;
    }
}
