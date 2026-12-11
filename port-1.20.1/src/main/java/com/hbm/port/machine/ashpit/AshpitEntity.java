package com.hbm.port.machine.ashpit;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.oven.OvenRegistration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityAshpit}: five take-only output slots and the five ash counters.
 * The door animation, client sync packet and pollution of the original are not ported; the
 * counters, thresholds, output rules and save data follow the original.
 */
public class AshpitEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 5;
    public static final int THRESHOLD_WOOD = 2000;
    public static final int THRESHOLD_COAL = 2000;
    public static final int THRESHOLD_MISC = 2000;
    public static final int THRESHOLD_FLY = 2000;
    public static final int THRESHOLD_SOOT = 8000;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public int ashLevelWood;
    public int ashLevelCoal;
    public int ashLevelMisc;
    public int ashLevelFly;
    public int ashLevelSoot;
    public boolean isFull;
    private int playersUsing;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    public AshpitEntity(BlockPos pos, BlockState state) { super(OvenRegistration.ASHPIT_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AshpitEntity ashpit) { ashpit.tick(); }

    /** TileEntityAshpit.updateEntity, server side. One ash per type and tick, as in the original. */
    public void tick() {
        for (AshType type : AshType.values()) processAsh(type);

        boolean full = !isEmpty();
        if (full != isFull) {
            isFull = full;
            setChanged();
        }
    }

    /** Original processAsh: consumes one threshold and either fills an empty slot or grows a matching stack. */
    public boolean processAsh(AshType type) {
        int level = getLevel(type);
        int threshold = threshold(type);
        if (level < threshold) return false;

        ItemStack ash = new ItemStack(itemFor(type));
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                items.set(i, ash);
            } else if (stack.getCount() < stack.getMaxStackSize() && ItemStack.isSameItemSameTags(stack, ash)) {
                stack.grow(1);
            } else {
                continue;
            }
            setLevel(type, level - threshold);
            setChanged();
            return true;
        }
        return false;
    }

    public void addAsh(AshType type, int amount) {
        if (amount <= 0) return;
        setLevel(type, getLevel(type) + amount);
        setChanged();
    }

    public int getLevel(AshType type) {
        return switch (type) {
            case WOOD -> ashLevelWood;
            case COAL -> ashLevelCoal;
            case MISC -> ashLevelMisc;
            case FLY -> ashLevelFly;
            case SOOT -> ashLevelSoot;
        };
    }

    public void setLevel(AshType type, int value) {
        switch (type) {
            case WOOD -> ashLevelWood = value;
            case COAL -> ashLevelCoal = value;
            case MISC -> ashLevelMisc = value;
            case FLY -> ashLevelFly = value;
            case SOOT -> ashLevelSoot = value;
        }
    }

    public static int threshold(AshType type) {
        return switch (type) {
            case WOOD -> THRESHOLD_WOOD;
            case COAL -> THRESHOLD_COAL;
            case MISC -> THRESHOLD_MISC;
            case FLY -> THRESHOLD_FLY;
            case SOOT -> THRESHOLD_SOOT;
        };
    }

    private static Item itemFor(AshType type) {
        return switch (type) {
            case WOOD -> HbmPort.ASH_WOOD.get();
            case COAL -> HbmPort.ASH_COAL.get();
            case MISC -> HbmPort.ASH_MISC.get();
            case FLY -> OvenRegistration.ASH_FLY.get();
            case SOOT -> OvenRegistration.ASH_SOOT.get();
        };
    }

    /** Opens the GUI counter of the original. */
    public void openInventory() {
        if (level != null && !level.isClientSide) playersUsing++;
    }

    public void closeInventory() {
        if (level != null && !level.isClientSide) playersUsing--;
    }

    public int playersUsing() { return playersUsing; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machine_ashpit"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new AshpitMenu(id, inventory, this); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() {
        for (ItemStack stack : items) if (!stack.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Only the ashpit itself may insert; the slots are outputs. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        ashLevelWood = tag.getInt("ashLevelWood");
        ashLevelCoal = tag.getInt("ashLevelCoal");
        ashLevelMisc = tag.getInt("ashLevelMisc");
        ashLevelFly = tag.getInt("ashLevelFly");
        ashLevelSoot = tag.getInt("ashLevelSoot");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("ashLevelWood", ashLevelWood);
        tag.putInt("ashLevelCoal", ashLevelCoal);
        tag.putInt("ashLevelMisc", ashLevelMisc);
        tag.putInt("ashLevelFly", ashLevelFly);
        tag.putInt("ashLevelSoot", ashLevelSoot);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
