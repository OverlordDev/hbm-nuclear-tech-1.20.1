package com.hbm.port.machine.workshop;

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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineRotaryFurnace}. The five machine
 * slots keep the original coordinates: three inputs at (8/26/44, 18), fluid identifier (8, 54)
 * and solid fuel (44, 54). The player inventory uses the original 176 x 186 layout at (8, 104)
 * and (8, 162).
 */
public class RotaryFurnaceMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = RotaryFurnaceEntity.INVENTORY_SIZE;

    private final Container container;
    private final ContainerData data;

    public RotaryFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RotaryFurnaceEntity.INVENTORY_SIZE),
                new SimpleContainerData(RotaryFurnaceEntity.DATA_COUNT), null);
    }

    public RotaryFurnaceMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(RotaryFurnaceEntity.INVENTORY_SIZE),
                new SimpleContainerData(RotaryFurnaceEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public RotaryFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private RotaryFurnaceMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(WorkshopRegistration.ROTARY_FURNACE_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof RotaryFurnaceEntity furnace) target = furnace;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, RotaryFurnaceEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, RotaryFurnaceEntity.DATA_COUNT);

        addSlot(new Slot(target, RotaryFurnaceEntity.SLOT_INPUT_1, 8, 18));
        addSlot(new Slot(target, RotaryFurnaceEntity.SLOT_INPUT_2, 26, 18));
        addSlot(new Slot(target, RotaryFurnaceEntity.SLOT_INPUT_3, 44, 18));
        addSlot(new Slot(target, RotaryFurnaceEntity.SLOT_FLUID_ID, 8, 54));
        addSlot(new Slot(target, RotaryFurnaceEntity.SLOT_FUEL, 44, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    public int progressPermille() { return this.data.get(RotaryFurnaceEntity.DATA_PROGRESS); }
    public float progress() { return this.progressPermille() / 1_000F; }
    public int burnTime() { return ShortSync.join(this.data.get(RotaryFurnaceEntity.DATA_BURN_TIME_LOW), this.data.get(RotaryFurnaceEntity.DATA_BURN_TIME_HIGH)); }
    public int maxBurnTime() { return ShortSync.join(this.data.get(RotaryFurnaceEntity.DATA_MAX_BURN_TIME_LOW), this.data.get(RotaryFurnaceEntity.DATA_MAX_BURN_TIME_HIGH)); }
    @Nullable public RotaryMaterial outputMaterial() { return RotaryMaterial.byId(this.data.get(RotaryFurnaceEntity.DATA_OUTPUT_TYPE)); }
    public int outputAmount() { return ShortSync.join(this.data.get(RotaryFurnaceEntity.DATA_OUTPUT_AMOUNT_LOW), this.data.get(RotaryFurnaceEntity.DATA_OUTPUT_AMOUNT_HIGH)); }
    public int maxOutput() { return RotaryFurnaceEntity.MAX_OUTPUT; }
    public int inputFill() { return this.data.get(RotaryFurnaceEntity.DATA_INPUT_FILL); }
    public int inputCapacity() { return RotaryFurnaceEntity.TANK_INPUT_CAPACITY; }
    public int inputTypeId() { return this.data.get(RotaryFurnaceEntity.DATA_INPUT_TYPE); }
    public int steamFill() { return this.data.get(RotaryFurnaceEntity.DATA_STEAM_FILL); }
    public int steamCapacity() { return RotaryFurnaceEntity.TANK_STEAM_CAPACITY; }
    public int spentFill() { return this.data.get(RotaryFurnaceEntity.DATA_SPENT_FILL); }
    public int spentCapacity() { return RotaryFurnaceEntity.TANK_SPENT_CAPACITY; }
    public int steamUsed() { return ShortSync.join(this.data.get(RotaryFurnaceEntity.DATA_STEAM_USED_LOW), this.data.get(RotaryFurnaceEntity.DATA_STEAM_USED_HIGH)); }
    public boolean progressing() { return this.data.get(RotaryFurnaceEntity.DATA_PROGRESSING) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof RotaryFurnaceEntity furnace ? furnace.stillValid(player) : this.container.stillValid(player);
    }

    /**
     * {@code transferStackInSlot}: machine slots out; solid fuel into 4, fluid identifiers into 3,
     * everything else into the three inputs 0..2.
     */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) {
            if (!this.moveItemStackTo(stack, RotaryFurnaceEntity.SLOT_FUEL, RotaryFurnaceEntity.SLOT_FUEL + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, RotaryFurnaceEntity.SLOT_FLUID_ID, RotaryFurnaceEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, RotaryFurnaceEntity.SLOT_INPUT_1, RotaryFurnaceEntity.SLOT_INPUT_3 + 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
