package com.hbm.port.machine.oreproc;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerMachineArcFurnaceLarge} with the original slot coordinates. */
public class ArcFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    @Nullable private final ArcFurnaceEntity furnace;

    public ArcFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ArcFurnaceEntity.INVENTORY_SIZE),
                new SimpleContainerData(ArcFurnaceEntity.DATA_COUNT), null);
    }

    public ArcFurnaceMenu(int id, Inventory inventory, ArcFurnaceEntity furnace, ContainerData data) {
        this(id, inventory, furnace, data, furnace);
    }

    private ArcFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable ArcFurnaceEntity furnace) {
        super(OreProcRegistration.ARC_FURNACE_MENU.get(), id);
        checkContainerSize(container, ArcFurnaceEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ArcFurnaceEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.furnace = furnace;

        for (int i = 0; i < 3; i++) addSlot(new Slot(container, i, 62 + i * 18, 22) {
            @Override public boolean mayPlace(ItemStack stack) { return ArcFurnaceEntity.isElectrode(stack); }
        });
        addSlot(new Slot(container, ArcFurnaceEntity.SLOT_BATTERY, 8, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, ArcFurnaceEntity.SLOT_UPGRADE, 152, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 5; col++) {
                addSlot(new InputSlot(container, ArcFurnaceEntity.SLOT_INPUT_START + col + row * 5, 44 + col * 18, 54 + row * 18));
            }
        }
        for (int i = 0; i < 5; i++) addSlot(new QueueSlot(container, ArcFurnaceEntity.SLOT_QUEUE_START + i, 44 + i * 18, 129));

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 232));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(data.get(ArcFurnaceEntity.DATA_POWER_LOW), data.get(ArcFurnaceEntity.DATA_POWER_HIGH)); }
    public int progress() { return data.get(ArcFurnaceEntity.DATA_PROGRESS); }
    public boolean isProgressing() { return data.get(ArcFurnaceEntity.DATA_PROGRESSING) != 0; }
    public boolean liquidMode() { return data.get(ArcFurnaceEntity.DATA_LIQUID_MODE) != 0; }
    public int lid() { return data.get(ArcFurnaceEntity.DATA_LID); }
    public long maxPower() { return ArcFurnaceEntity.MAX_POWER; }
    public int maxLiquid() { return ArcFurnaceEntity.MAX_LIQUID; }

    public List<MoltenStack> liquids() {
        int count = Math.min(data.get(ArcFurnaceEntity.DATA_LIQUID_COUNT), ArcFurnaceEntity.MAX_SYNCED_LIQUIDS);
        List<MoltenStack> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int base = ArcFurnaceEntity.DATA_LIQUID_START + i * 3;
            MoltenMaterial material = MoltenMaterials.byId(data.get(base));
            if (material == null) continue;
            int amount = ShortSync.join(data.get(base + 1), data.get(base + 2));
            if (amount > 0) result.add(new MoltenStack(material, amount));
        }
        return result;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code IControlReceiver.receiveControl}: the liquid-mode button. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && this.furnace != null) {
            this.furnace.toggleLiquidMode();
            return true;
        }
        return false;
    }

    /** {@code ContainerMachineArcFurnaceLarge.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < ArcFurnaceEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, ArcFurnaceEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ArcFurnaceEntity.SLOT_UPGRADE, ArcFurnaceEntity.SLOT_UPGRADE + 1, false)) return ItemStack.EMPTY;
        } else if (ArcFurnaceEntity.isElectrode(stack)) {
            if (!this.moveItemStackTo(stack, ArcFurnaceEntity.SLOT_ELECTRODE_0, ArcFurnaceEntity.SLOT_ELECTRODE_2 + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, ArcFurnaceEntity.SLOT_QUEUE_START, ArcFurnaceEntity.SLOT_QUEUE_END + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** {@code SlotArcFurnace}: input-grid stack limit and solid-mode output-fit check. */
    private final class InputSlot extends Slot {
        private InputSlot(Container container, int id, int x, int y) { super(container, id, x, y); }

        @Override public boolean mayPlace(ItemStack stack) {
            if (furnace == null) return true;
            if (furnace.liquidMode) return true;
            ArcFurnaceRecipe recipe = ArcFurnaceRecipes.findSolid(furnace.getLevel(), stack);
            if (recipe == null || !recipe.hasSolid()) return false;
            return recipe.solidOutput().getCount() * stack.getCount() <= recipe.solidOutput().getMaxStackSize()
                    && stack.getCount() <= furnace.getMaxInputSize();
        }

        @Override public int getMaxStackSize(ItemStack stack) {
            if (furnace == null) return 64;
            return this.hasItem() ? furnace.getMaxInputSize() : 1;
        }
    }

    /** {@code SlotNonRetarded} for the five queue slots: the original item-valid rule. */
    private final class QueueSlot extends Slot {
        private QueueSlot(Container container, int id, int x, int y) { super(container, id, x, y); }

        @Override public boolean mayPlace(ItemStack stack) {
            return furnace == null || container.canPlaceItem(this.getSlotIndex(), stack);
        }
    }
}
