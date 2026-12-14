package com.hbm.port.machine.annihilator;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.item.battery.ItemBatteryCreative;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityForceField}.
 *
 * <p>The values are the original defaults: 1,000,000 HE buffer, 1,000 HE/t base drain, +500 HE/t
 * per radius upgrade and +250 HE/t per health upgrade, base radius 16, +16 per radius upgrade,
 * 100 health, +50 per health upgrade, 100 + radius ticks of cooldown after a break and one percent
 * of max health regenerated per tick. The original JSON config keys are not ported; those defaults
 * are compile-time constants here.</p>
 *
 * <p>The field pushes non-player entities that cross its boundary and spends health on the impact
 * ({@code height * width * width * speed * 50}). That is the original missile interaction: missiles
 * are entities and are teleported out exactly like any other entity. Nukes are not entities in
 * either version (the block detonates directly), so there is no explosion interception in the
 * original and none is invented here. Particles, the loop sound and the TESR are not ported.</p>
 */
public class ForceFieldEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver {
    public static final int INVENTORY_SIZE = 3;
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_RANGE_UPGRADE = 1;
    public static final int SLOT_HEALTH_UPGRADE = 2;
    public static final long MAX_POWER = 1_000_000L;
    public static final int BASE_CONSUMPTION = 1_000;
    public static final int RADIUS_CONSUMPTION = 500;
    public static final int SHIELD_CONSUMPTION = 250;
    public static final int BASE_RADIUS = 16;
    public static final int RADIUS_UPGRADE = 16;
    public static final int SHIELD_UPGRADE = 50;
    public static final double COOLDOWN_MODIFIER = 1.0D;
    public static final double HEALTH_REGEN_MODIFIER = 1.0D;
    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_HEALTH = 2;
    public static final int DATA_MAX_HEALTH = 3;
    public static final int DATA_ON = 4;
    public static final int DATA_COLOR = 5;
    public static final int DATA_COOLDOWN = 6;
    public static final int DATA_RADIUS = 7;
    public static final int DATA_COUNT = 8;
    private static final int[] ACCESS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public int health = 100;
    public int maxHealth = 100;
    public long power;
    public int powerCons;
    public int cooldown;
    public int blink;
    public float radius = 16F;
    public boolean isOn;
    public int color = 0x0000FF;
    @Nullable private String customName;

    private final List<Entity> outside = new ArrayList<>();
    private final List<Entity> inside = new ArrayList<>();
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return (int) (power & 0x7FFF);
            if (index == DATA_POWER_HIGH) return (int) ((power >>> 15) & 0x7FFF);
            if (index == DATA_HEALTH) return health;
            if (index == DATA_MAX_HEALTH) return maxHealth;
            if (index == DATA_ON) return isOn ? 1 : 0;
            if (index == DATA_COLOR) return color;
            if (index == DATA_COOLDOWN) return cooldown;
            if (index == DATA_RADIUS) return (int) radius;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ForceFieldEntity(BlockPos pos, BlockState state) {
        super(AnnihilatorRegistration.MACHINE_FORCEFIELD_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ForceFieldEntity forceField) {
        forceField.tick();
    }

    /** {@code TileEntityForceField.updateEntity}, server side, minus particles and the TEFF packet. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        int rangeStack = 0;
        int healthStack = 0;
        this.radius = BASE_RADIUS;
        this.maxHealth = 100;

        Item rangeUpgrade = originalUpgrade("upgrade_radius");
        ItemStack rangeSlot = this.items.get(SLOT_RANGE_UPGRADE);
        if (!rangeSlot.isEmpty() && rangeUpgrade != null && rangeSlot.is(rangeUpgrade)) {
            rangeStack = rangeSlot.getCount();
            this.radius += rangeStack * RADIUS_UPGRADE;
        }

        Item healthUpgrade = originalUpgrade("upgrade_health");
        ItemStack healthSlot = this.items.get(SLOT_HEALTH_UPGRADE);
        if (!healthSlot.isEmpty() && healthUpgrade != null && healthSlot.is(healthUpgrade)) {
            healthStack = healthSlot.getCount();
            this.maxHealth += healthStack * SHIELD_UPGRADE;
        }

        this.powerCons = BASE_CONSUMPTION + rangeStack * RADIUS_CONSUMPTION + healthStack * SHIELD_CONSUMPTION;
        this.power = this.chargeFromItems();

        if (this.blink > 0) {
            this.blink--;
            this.color = 0xFF0000;
        } else {
            this.color = 0x00FF00;
        }

        if (this.cooldown > 0) {
            this.cooldown--;
        } else {
            if (this.health < this.maxHealth) this.health += (int) ((this.maxHealth / 100) * HEALTH_REGEN_MODIFIER);
            if (this.health > this.maxHealth) this.health = this.maxHealth;
        }

        if (this.isOn && this.cooldown == 0 && this.health > 0 && this.power >= this.powerCons) {
            this.doField(this.radius);
            this.power -= this.powerCons;
        } else {
            this.outside.clear();
            this.inside.clear();
        }

        if (this.power < this.powerCons) this.power = 0;
    }

    /** {@code Library.chargeTEFromItems(slots, 0, power, maxPower)}. */
    private long chargeFromItems() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty()) return this.power;
        if (stack.getItem() instanceof ItemBatteryCreative) return MAX_POWER;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batteryCharge = battery.getCharge(stack);
            long batteryRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(MAX_POWER - this.power, batteryRate), batteryCharge);
            battery.dischargeBattery(stack, toDischarge);
            return this.power + toDischarge;
        }
        return this.power;
    }

    /** {@code impact}: {@code (int)(height * width * width * speed * 50)}. */
    private int impact(Entity entity) {
        double mass = entity.getBbHeight() * entity.getBbWidth() * entity.getBbWidth();
        double speed = this.getMotionWithFallback(entity);
        return (int) (mass * speed * 50D);
    }

    /** {@code damage}: a hit above one 250th of max health blinks, a dead field goes on cooldown. */
    private void damage(int ouch) {
        this.health -= ouch;
        if (ouch >= this.maxHealth / 250) this.blink = 5;
        if (this.health <= 0) {
            this.health = 0;
            this.cooldown = (int) (100 + this.radius * COOLDOWN_MODIFIER);
        }
    }

    /** {@code doField}: the two original crossing rules, instruction for instruction. */
    private void doField(float rad) {
        List<Entity> outsideLegacy = new ArrayList<>(this.outside);
        List<Entity> insideLegacy = new ArrayList<>(this.inside);
        this.outside.clear();
        this.inside.clear();

        double cx = this.worldPosition.getX() + 0.5D;
        double cy = this.worldPosition.getY() + 0.5D;
        double cz = this.worldPosition.getZ() + 0.5D;

        List<Entity> entities = this.level.getEntities((Entity) null, new AABB(
                cx - (rad + 25D), cy - (rad + 25D), cz - (rad + 25D),
                cx + (rad + 25D), cy + (rad + 25D), cz + (rad + 25D)));

        for (Entity entity : entities) {
            if (entity instanceof Player) continue;

            double dist = Math.sqrt(Math.pow(cx - entity.getX(), 2) + Math.pow(cy - entity.getY(), 2) + Math.pow(cz - entity.getZ(), 2));
            boolean out = dist > rad;

            if (!outsideLegacy.contains(entity) && !insideLegacy.contains(entity)) {
                if (out) this.outside.add(entity);
                else this.inside.add(entity);
                continue;
            }

            if (outsideLegacy.contains(entity) && !out) {
                Vec3 vec = new Vec3(cx - entity.getX(), cy - entity.getY(), cz - entity.getZ()).normalize();
                double mx = -vec.x * (rad + 1);
                double my = -vec.y * (rad + 1);
                double mz = -vec.z * (rad + 1);
                entity.moveTo(cx + mx, cy + my, cz + mz, 0F, 0F);

                double motion = entity.getDeltaMovement().length();
                entity.setDeltaMovement(vec.x * -motion, vec.y * -motion, vec.z * -motion);
                entity.setPos(entity.getX() - entity.getDeltaMovement().x,
                        entity.getY() - entity.getDeltaMovement().y,
                        entity.getZ() - entity.getDeltaMovement().z);

                this.outside.add(entity);
                this.damage(this.impact(entity));
            } else if (insideLegacy.contains(entity) && out) {
                Vec3 vec = new Vec3(cx - entity.getX(), cy - entity.getY(), cz - entity.getZ()).normalize();
                double mx = -vec.x * (rad - 1);
                double my = -vec.y * (rad - 1);
                double mz = -vec.z * (rad - 1);
                entity.moveTo(cx + mx, cy + my, cz + mz, 0F, 0F);

                double motion = entity.getDeltaMovement().length();
                entity.setDeltaMovement(vec.x * motion, vec.y * motion, vec.z * motion);
                entity.setPos(entity.getX() - entity.getDeltaMovement().x,
                        entity.getY() - entity.getDeltaMovement().y,
                        entity.getZ() - entity.getDeltaMovement().z);

                this.inside.add(entity);
                this.damage(this.impact(entity));
            } else {
                if (out) this.outside.add(entity);
                else this.inside.add(entity);
            }
        }
    }

    /** {@code getMotionWithFallback}: the smaller of the motion vector and the position delta. */
    private double getMotionWithFallback(Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        Vec3 delta = new Vec3(entity.getX() - entity.xOld, entity.getY() - entity.yOld, entity.getZ() - entity.zOld);
        double motionLength = motion.length();
        double deltaLength = delta.length();
        if (motionLength == 0D) return deltaLength;
        if (deltaLength == 0D) return motionLength;
        return Math.min(motionLength, deltaLength);
    }

    /** The original resolves {@code ModItems.upgrade_radius}/{@code upgrade_health} in the item registry. */
    @Nullable private static Item originalUpgrade(String path) {
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation("hbm", path)).orElse(null);
    }

    public int getHealthScaled(int scale) { return (this.health * scale) / this.maxHealth; }
    public long getPowerScaled(long scale) { return (this.power * scale) / MAX_POWER; }

    /// INVENTORY ///

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code isItemValidForSlot}: a battery in slot 0, anything in slot 1, nothing in slot 2. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return stack.getItem() instanceof IBatteryItem;
        if (slot == SLOT_RANGE_UPGRADE) return true;
        return false;
    }

    @Override public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 64D;
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    public void setCustomName(String name) {
        this.customName = name;
        this.setChanged();
    }

    public boolean hasCustomName() { return this.customName != null && !this.customName.isEmpty(); }

    @Override public Component getDisplayName() {
        return this.hasCustomName() ? Component.literal(this.customName) : Component.translatable("container.hbm.forceField");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ForceFieldMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }
    /** {@code canConnect}: every direction except up (and unknown). */
    @Override public boolean canConnect(Direction side) { return side != null && side != Direction.UP; }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.getLong("powerTime");
        this.health = tag.getInt("health");
        this.maxHealth = tag.getInt("maxHealth");
        this.cooldown = tag.getInt("cooldown");
        this.blink = tag.getInt("blink");
        this.radius = tag.getFloat("radius");
        this.isOn = tag.getBoolean("isOn");
        OriginalItemNbt.read(tag, this.items);
        this.customName = tag.contains("name") ? tag.getString("name") : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("powerTime", this.power);
        tag.putInt("health", this.health);
        tag.putInt("maxHealth", this.maxHealth);
        tag.putInt("cooldown", this.cooldown);
        tag.putInt("blink", this.blink);
        tag.putFloat("radius", this.radius);
        tag.putBoolean("isOn", this.isOn);
        OriginalItemNbt.write(tag, this.items);
        if (this.customName != null) tag.putString("name", this.customName);
    }

    /// CAPABILITIES ///

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
}
