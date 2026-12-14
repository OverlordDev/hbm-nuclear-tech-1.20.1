package com.hbm.port.machine.satellite;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.missile.EntitySatellitePod}, the cargo lander of
 * {@code SatelliteBase.tryRequestItems}.
 *
 * <p>Flight values are the original ones: spawn at y 300, a maximum descent of 0.75 blocks per
 * tick, braking from {@code callerYPos + 25} by 0.01 per tick down to 0.025, a 100-tick unloading
 * timer after touchdown, then the cargo is moved into the first 15 slots of the {@link SatDockEntity}
 * below and any remainder is dropped. The original added a 15 radius weapon explosion when the pod
 * was shot down; that path is not ported because it needs {@code ExplosionLarge.spawnShrapnelShower}
 * and the dropship renderer. The legs animation and the {@code state} NBT field are cosmetic and
 * are not ported.</p>
 */
public class SatelliteCargoPodEntity extends Entity {
    /** {@code pod.setPosition(x + 0.5, 300, z + 0.5)} in {@code SatelliteBase.tryRequestItems}. */
    public static final double SPAWN_HEIGHT = 300D;
    /** {@code if(this.timer >= 100) this.unloadItems();}. */
    public static final int LANDING_TIME = 100;
    /** {@code if(this.posY < this.callerYPos + 25) this.speed -= 0.01;}. */
    public static final double BRAKE_DISTANCE = 25D;
    public static final double BRAKE_STEP = 0.01D;
    public static final double MIN_SPEED = 0.025D;
    public static final double MAX_SPEED = 0.75D;

    public ItemStack[] cargo = new ItemStack[0];
    public int callerYPos;
    public int timer;
    public double speed = MAX_SPEED;

    public SatelliteCargoPodEntity(EntityType<? extends SatelliteCargoPodEntity> type, Level level) {
        super(type, level);
    }

    public SatelliteCargoPodEntity(Level level) {
        this(SatelliteFxRegistration.CARGO_POD.get(), level);
    }

    public SatelliteCargoPodEntity setup(int caller, ItemStack... slots) {
        this.callerYPos = caller;
        this.cargo = slots;
        return this;
    }

    @Override protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.cargo.length <= 0) {
            this.discard();
            return;
        }

        if (this.timer > 0) {
            this.timer++;
            this.setPos(this.getX(), Math.ceil(this.getY()), this.getZ());
            if (this.timer >= LANDING_TIME) this.unloadItems();
            return;
        }

        if (this.onGround()) {
            this.speed = 0D;
            this.timer = 1;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (this.getY() < this.callerYPos + BRAKE_DISTANCE) this.speed -= BRAKE_STEP;
        this.speed = Mth.clamp(this.speed, MIN_SPEED, MAX_SPEED);
        this.setDeltaMovement(0D, -this.speed, 0D);
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    /** Tries to fill the dock below, then drops everything that did not fit. */
    public void unloadItems() {
        int x = Mth.floor(this.getX());
        int y = Mth.floor(this.getY() - 0.5D);
        int z = Mth.floor(this.getZ());

        if (this.level().getBlockEntity(new BlockPos(x, y, z)) instanceof SatDockEntity dock) {
            for (int i = 0; i < this.cargo.length; i++) {
                if (this.cargo[i] == null || this.cargo[i].isEmpty()) continue;
                this.cargo[i] = insert(dock, this.cargo[i]);
            }
        }

        for (int i = 0; i < this.cargo.length; i++) {
            if (this.cargo[i] == null || this.cargo[i].isEmpty()) continue;
            this.spawnAtLocation(this.cargo[i], 0.25F);
        }

        this.cargo = new ItemStack[0];
        this.discard();
    }

    /** {@code InventoryUtil.tryAddItemToInventory(dock.slots, 0, 14, stack)}. */
    private static ItemStack insert(SatDockEntity dock, ItemStack stack) {
        for (int slot = 0; slot < SatDockEntity.STORAGE_SLOTS && !stack.isEmpty(); slot++) {
            ItemStack existing = dock.getItem(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
            int space = Math.min(existing.getMaxStackSize(), stack.getMaxStackSize()) - existing.getCount();
            if (space <= 0) continue;
            int moved = Math.min(space, stack.getCount());
            existing.grow(moved);
            stack.shrink(moved);
        }
        for (int slot = 0; slot < SatDockEntity.STORAGE_SLOTS && !stack.isEmpty(); slot++) {
            if (!dock.getItem(slot).isEmpty()) continue;
            dock.setItem(slot, stack.copy());
            stack.setCount(0);
        }
        return stack;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.timer = tag.getInt("timer");
        this.callerYPos = tag.getInt("callerYPos");
        this.speed = tag.getDouble("speed");

        int itemCount = tag.getInt("itemCount");
        ListTag items = tag.getList("items", Tag.TAG_COMPOUND);
        this.cargo = new ItemStack[itemCount];
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getByte("slot") & 255;
            if (slot >= 0 && slot < this.cargo.length) this.cargo[slot] = ItemStack.of(itemTag);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("timer", this.timer);
        tag.putInt("callerYPos", this.callerYPos);
        tag.putDouble("speed", this.speed);

        tag.putInt("itemCount", this.cargo.length);
        ListTag items = new ListTag();
        for (int i = 0; i < this.cargo.length; i++) {
            if (this.cargo[i] == null || this.cargo[i].isEmpty()) continue;
            CompoundTag itemTag = new CompoundTag();
            itemTag.putByte("slot", (byte) i);
            this.cargo[i].save(itemTag);
            items.add(itemTag);
        }
        tag.put("items", items);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean canBeCollidedWith() { return true; }
}
