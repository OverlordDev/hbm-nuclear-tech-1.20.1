package com.hbm.port.block.deco2;

import com.hbm.port.item.lock.ILockable;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class CabinetEntity extends RandomizableContainerBlockEntity implements WorldlyContainer, ILockable {
    private NonNullList<ItemStack> items = NonNullList.withSize(8, ItemStack.EMPTY);
    private int users, timer;
    private float lower, upper;
    private final CompoundTag lockData = new CompoundTag();

    CabinetEntity(BlockPos pos, BlockState state) { super(Deco2PropsRegistration.CABINET.get(), pos, state); }

    @Override protected Component getDefaultName() { return Component.translatableWithFallback("container.hbm.file_cabinet", "Filing Cabinet"); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override public int getContainerSize() { return 8; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    @Override public boolean canPlaceItem(int index, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) { return false; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new CabinetMenu(id, inv, this); }
    @Override public void startOpen(Player player) { users++; }
    @Override public void stopOpen(Player player) { users--; }

    /// {@code TileEntityLockableBase} over the persisted lock tag.

    @Override public boolean isLocked() { return lockData.getBoolean("isLocked"); }

    @Override public void lock() { lockData.putBoolean("isLocked", true); setChanged(); }

    @Override public void unlock() { lockData.putBoolean("isLocked", false); setChanged(); }

    @Override public void setPins(int pins) { lockData.putInt("lock", pins); setChanged(); }

    @Override public int getPins() { return lockData.getInt("lock"); }

    @Override public void setMod(double mod) { lockData.putDouble("lockMod", mod); setChanged(); }

    @Override public double getMod() { return lockData.contains("lockMod") ? lockData.getDouble("lockMod") : 0.1D; }

    @Override public boolean isCheesable() { return !lockData.contains("cheesable") || lockData.getBoolean("cheesable"); }

    @Override public void setCheesable(boolean cheesable) { lockData.putBoolean("cheesable", cheesable); setChanged(); }

    boolean accessible(Player player) {
        return canAccess(player);
    }

    @Override public boolean canOpen(Player player) {
        return accessible(player) && super.canOpen(player);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        lockData.putBoolean("isLocked", tag.getBoolean("isLocked"));
        lockData.putInt("lock", tag.getInt("lock"));
        lockData.putDouble("lockMod", tag.getDouble("lockMod"));
        lockData.putBoolean("cheesable", !tag.contains("cheesable") || tag.getBoolean("cheesable"));
        items.clear();
        if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.merge(lockData);
        if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items);
    }

    private void sound(String sound, float volume, float pitch) {
        HbmSounds.play(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, sound, volume, pitch);
    }

    void tick() {
        timer = users > 0 ? Math.min(10, timer + 1) : 0;
        float speed = users > 0 ? 1F / 16 : 1F / 25;
        if (users > 0) {
            if (lower == 0 && upper == 0) sound("block.crateOpen", .8F, 1);
            if (upper + speed >= .8F && lower < .8F) sound("block.crateOpen", .5F, level.random.nextFloat() * .1F + .7F);
            if (lower + speed >= .8F && lower < .8F) sound("block.crateOpen", .5F, level.random.nextFloat() * .1F + .7F);
            lower += speed;
            if (timer >= 10) upper += speed;
        } else if (lower > 0) {
            if (upper - speed < .4F && upper >= .4F && upper != lower) sound("block.crateClose", .8F, 1);
            if (lower - speed < .4F && lower >= .4F) sound("block.crateClose", .8F, 1);
            lower -= speed;
            upper -= speed;
        }
        lower = Mth.clamp(lower, 0, .8F);
        upper = Mth.clamp(upper, 0, .8F);
    }
}
