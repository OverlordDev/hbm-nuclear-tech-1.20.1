package com.hbm.port.block.crate;

import com.hbm.port.item.lock.ILockable;
import com.hbm.port.sound.HbmSounds;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

class CrateEntity extends BlockEntity implements WorldlyContainer, ILockable {
    private final SimpleContainer inventory;
    private final int[] slots;
    private final CompoundTag flags = new CompoundTag();
    private Component name;
    boolean suppressSpill;
    private LazyOptional<SidedInvWrapper> handler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP));

    CrateEntity(BlockPos pos, BlockState state) {
        this(CrateRegistration.ENTITY.get(), pos, state);
    }

    CrateEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inventory = new SimpleContainer(((BlockStorageCrate) state.getBlock()).size);
        slots = IntStream.range(0, inventory.getContainerSize()).toArray();
        inventory.addListener(ignored -> setChanged());
    }

    boolean locked() { return flags.contains("lock") && (!flags.contains("isLocked") || flags.getBoolean("isLocked")); }

    private void readFlags(CompoundTag tag) {
        flags.remove("lock");
        flags.remove("isLocked");
        flags.remove("lockMod");
        flags.remove("cheesable");
        flags.remove("spiders");
        if (tag.contains("lock")) {
            flags.putInt("lock", tag.getInt("lock"));
            flags.putDouble("lockMod", tag.getDouble("lockMod"));
            // Unlocking keeps the pins (TileEntityLockableBase.unlock), so isLocked is its
            // own flag; legacy tags without it are locked whenever a lock is present.
            flags.putBoolean("isLocked", !tag.contains("isLocked") || tag.getBoolean("isLocked"));
            flags.putBoolean("cheesable", !tag.contains("cheesable") || tag.getBoolean("cheesable"));
        }
        if (tag.getBoolean("spiders")) flags.putBoolean("spiders", true);
    }

    /// {@code TileEntityLockableBase} over the crate flag tag (lock/lockMod/isLocked/cheesable).

    @Override public boolean isLocked() { return locked(); }

    @Override public void lock() {
        flags.putBoolean("isLocked", true);
        setChanged();
    }

    @Override public void unlock() {
        flags.putBoolean("isLocked", false);
        setChanged();
    }

    @Override public void setPins(int pins) {
        flags.putInt("lock", pins);
        setChanged();
    }

    @Override public int getPins() { return flags.getInt("lock"); }

    @Override public void setMod(double mod) {
        flags.putDouble("lockMod", mod);
        setChanged();
    }

    @Override public double getMod() { return flags.contains("lockMod") ? flags.getDouble("lockMod") : 0.1D; }

    @Override public boolean isCheesable() { return !flags.contains("cheesable") || flags.getBoolean("cheesable"); }

    @Override public void setCheesable(boolean cheesable) {
        flags.putBoolean("cheesable", cheesable);
        setChanged();
    }

    void unpack(ItemStack stack) {
        CompoundTag tag = stack.hasTag() ? stack.getTag() : new CompoundTag();
        readFlags(tag);
        name = stack.hasCustomHoverName() ? stack.getHoverName() : null;
        StorageCrateItem.readSlots(inventory, tag);
        setChanged();
    }

    ItemStack pack() {
        ItemStack stack = new ItemStack(getBlockState().getBlock());
        CompoundTag tag = flags.copy();
        StorageCrateItem.writeSlots(inventory, tag);
        if (!tag.isEmpty()) {
            tag.putLong("stacklock", level.random.nextLong());
            stack.setTag(tag);
        }
        if (name != null) stack.setHoverName(name);
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.merge(flags);
        tag.putBoolean("isLocked", locked());
        if (name != null) tag.putString("name", Component.Serializer.toJson(name));
        ListTag items = new ListTag();
        for (int i : slots) {
            if (getItem(i).isEmpty()) continue;
            CompoundTag item = getItem(i).save(new CompoundTag());
            item.putByte("slot", (byte) i);
            items.add(item);
        }
        tag.put("items", items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readFlags(tag);
        name = tag.contains("name") ? Component.Serializer.fromJson(tag.getString("name")) : null;
        inventory.clearContent();
        ListTag items = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            int slot = item.getByte("slot");
            if (slot >= 0 && slot < slots.length) inventory.setItem(slot, ItemStack.of(item));
        }
    }

    Component defaultTitle() {
        return getBlockState().getBlock().getName();
    }

    void open(Player player, InteractionHand hand) {
        if (!canAccess(player)) return;
        Component title = name != null ? name : defaultTitle();
        CrateMenu.open(player, this, title, -1);
        spiders(player, Vec3.atLowerCornerOf(worldPosition), flags);
        setChanged();
    }

    static void spiders(Player player, Vec3 origin, CompoundTag tag) {
        if (!tag.getBoolean("spiders")) return;
        var level = player.level();
        for (int i = 0; i < 3; i++) {
            CaveSpider spider = new CaveSpider(net.minecraft.world.entity.EntityType.CAVE_SPIDER, level);
            spider.moveTo(origin.x + level.random.nextGaussian() * 2, origin.y + 1, origin.z + level.random.nextGaussian() * 2,
                    level.random.nextFloat(), 0);
            spider.setTarget(player);
            level.addFreshEntity(spider);
        }
        tag.remove("spiders");
    }

    @Override public void startOpen(Player player) { sound("block.crateOpen"); }
    @Override public void stopOpen(Player player) { sound("block.crateClose"); }
    private void sound(String id) {
        HbmSounds.play(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, id, 1, 1);
    }

    @Override public boolean stillValid(Player player) { return level.getBlockEntity(worldPosition) == this && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64; }
    @Override public int getContainerSize() { return slots.length; }
    @Override public boolean isEmpty() { return inventory.isEmpty(); }
    @Override public ItemStack getItem(int i) { return inventory.getItem(i); }
    @Override public ItemStack removeItem(int i, int count) { return inventory.removeItem(i, count); }
    @Override public ItemStack removeItemNoUpdate(int i) { return inventory.removeItemNoUpdate(i); }
    @Override public void setItem(int i, ItemStack stack) { inventory.setItem(i, stack); }
    @Override public void clearContent() { inventory.clearContent(); }
    @Override public int[] getSlotsForFace(Direction face) { return slots; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction face) { return !locked(); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction face) { return !locked(); }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(cap, side);
    }

    @Override public void invalidateCaps() { super.invalidateCaps(); handler.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); handler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP)); }
}
