package com.hbm.port.machine.mixer;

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
 * Port of {@code com.hbm.inventory.container.ContainerMixer}. The five machine slots keep the
 * original coordinates: battery (12, 72), solid input (52, 72), fluid ID (126, 72) and the two
 * upgrades (148, 18) / (148, 36). The player inventory uses the original 176 x 204 layout at
 * (8, 122) and (8, 180).
 *
 * <p>All five machine slots are plain {@code SlotNonRetarded} slots in the original, so manual
 * placement is filtered only by {@code isItemValidForSlot}; the port keeps that split through
 * {@link MixerEntity#canPlaceItem}. Power and the three tank fills fit a sync short (10,000 and
 * 24,000), so no value splitting is needed.</p>
 */
public class MixerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public MixerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MixerEntity.INVENTORY_SIZE),
                new SimpleContainerData(MixerEntity.DATA_COUNT), null);
    }

    public MixerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(MixerEntity.INVENTORY_SIZE),
                new SimpleContainerData(MixerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public MixerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private MixerMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(MixerRegistration.MACHINE_MIXER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof MixerEntity mixer) target = mixer;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, MixerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, MixerEntity.DATA_COUNT);

        addSlot(new Slot(target, MixerEntity.SLOT_BATTERY, 12, 72));
        addSlot(new Slot(target, MixerEntity.SLOT_ITEM_INPUT, 52, 72));
        addSlot(new Slot(target, MixerEntity.SLOT_FLUID_ID, 126, 72));
        addSlot(new Slot(target, MixerEntity.SLOT_UPGRADE_A, 148, 18));
        addSlot(new Slot(target, MixerEntity.SLOT_UPGRADE_B, 148, 36));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() { return this.data.get(MixerEntity.DATA_POWER); }
    public long maxPower() { return this.data.get(MixerEntity.DATA_MAX_POWER); }
    public int progress() { return this.data.get(MixerEntity.DATA_PROGRESS); }
    public int processTime() { return this.data.get(MixerEntity.DATA_PROCESS_TIME); }
    public int recipeIndex() { return this.data.get(MixerEntity.DATA_RECIPE_INDEX); }
    public int recipeCount() { return this.data.get(MixerEntity.DATA_RECIPE_COUNT); }
    public boolean wasOn() { return this.data.get(MixerEntity.DATA_WAS_ON) != 0; }
    public int tankFill(int tank) { return this.data.get(MixerEntity.DATA_TANK_FILL + tank); }
    public int tankTypeId(int tank) { return this.data.get(MixerEntity.DATA_TANK_TYPE + tank); }

    public int tankCapacity(int tank) {
        return tank < 2 ? MixerEntity.INPUT_TANK_CAPACITY : MixerEntity.OUTPUT_TANK_CAPACITY;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof MixerEntity mixer ? mixer.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, upgrades and valid inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MixerEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, MixerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, MixerEntity.SLOT_UPGRADE_A, MixerEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, MixerEntity.SLOT_ITEM_INPUT, MixerEntity.SLOT_ITEM_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector button: 0 = next, 1 = previous, sent as a vanilla container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof MixerEntity mixer) mixer.cycleRecipe(id == 0 ? 1 : -1);
        return true;
    }
}
