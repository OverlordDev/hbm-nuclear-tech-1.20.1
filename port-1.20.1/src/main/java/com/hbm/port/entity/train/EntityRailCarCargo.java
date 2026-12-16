package com.hbm.port.entity.train;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of {@code EntityRailCarCargo}: a rail car with an item inventory (synched slot 10 = occupied count). */
public abstract class EntityRailCarCargo extends EntityRailCarBase implements Container {
    /** Original data watcher slot 10. */
    protected static final EntityDataAccessor<Integer> OCCUPIED =
            SynchedEntityData.defineId(EntityRailCarCargo.class, EntityDataSerializers.INT);

    protected String entityName;
    protected final List<ItemStack> slots = new ArrayList<>();

    protected EntityRailCarCargo(EntityType<? extends EntityRailCarCargo> type, Level level) {
        super(type, level);
        for (int i = 0; i < getContainerSize(); i++) slots.add(ItemStack.EMPTY);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OCCUPIED, 0);
    }

    public int countOccupiedSlots() {
        int count = 0;
        for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) count++;
        return count;
    }

    public int occupiedSlots() { return this.entityData.get(OCCUPIED); }

    @Override public boolean isEmpty() { return countOccupiedSlots() == 0; }
    @Override public ItemStack getItem(int slot) { return slots.get(slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        slots.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = slots.get(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (stack.getCount() <= amount) {
            slots.set(slot, ItemStack.EMPTY);
            return stack;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) slots.set(slot, ItemStack.EMPTY);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = slots.get(slot);
        slots.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override public void clearContent() { slots.replaceAll(stack -> ItemStack.EMPTY); }
    @Override public void setChanged() { }
    @Override public int getMaxStackSize() { return 64; }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.distanceToSqr(this) <= 64.0D;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) this.entityData.set(OCCUPIED, countOccupiedSlots());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("Slot", (byte) i);
            list.add(entry);
        }
        tag.put("Items", list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (int i = 0; i < slots.size(); i++) slots.set(i, ItemStack.EMPTY);
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot >= 0 && slot < slots.size()) slots.set(slot, ItemStack.of(entry));
        }
        this.entityData.set(OCCUPIED, countOccupiedSlots());
    }

    public boolean hasCustomInventoryName() { return entityName != null; }
    public String getEntityName() { return entityName; }
    public void setEntityName(String name) { this.entityName = name; }
    public String getInventoryName() { return entityName != null ? entityName : getType().getDescriptionId(); }
}
