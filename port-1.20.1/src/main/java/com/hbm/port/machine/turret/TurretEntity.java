package com.hbm.port.machine.turret;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.entity.train.EntityRailCarBase;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.SpentCasing;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Port of {@code com.hbm.tileentity.turret.TileEntityTurretBaseNT}; the radar command
 * subclass lives in {@link TurretRadarCommandEntity}.
 *
 * <p>Transferred exactly: the eleven slots (0 = AI chip, 1..9 = ammo, 10 = battery), the rotation
 * state in radians, the 4.5 deg/t yaw and 3 deg/t pitch default speeds, 30 deg elevation and
 * depression, the 5 deg firing inaccuracy, 10 tick detector interval, 32 block range and 3 block
 * grace, 100 HE/tick consumption, the target seek order (nearest acceptable entity in line of
 * sight), the line-of-sight rule including invisible entities and the swivel range,
 * {@code alignTurret}/{@code turnTowardsAngle} with the 360 degree wrap-around handling, the ammo
 * lookup by slot order and the original NBT keys.</p>
 *
 * <p>The turrets2 slice adds the original biometry chip whitelist ({@link #getWhitelist()},
 * {@code addName}/{@code removeName}/{@code receiveControl}), the RoR functions, the
 * {@link ComputerPeripheral} OpenComputers callbacks, slot 10 battery charging, the casing
 * payloads ({@link TurretCasings}) and the radar command receiver. The remaining deviations
 * (casing particle renderer, OpenComputers driver) are documented in
 * {@code merge/turrets2/NOTES.md}.</p>
 */
public abstract class TurretEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, RadioEndpoint.Interactive, ComputerPeripheral {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public static final int SLOT_CHIP = 0;
    public static final int SLOT_AMMO_FIRST = 1;
    public static final int SLOT_AMMO_LAST = 9;
    public static final int SLOT_BATTERY = 10;
    public static final int SLOT_COUNT = 11;
    /** Original {@code WeaponConfig.ciwsHitrate} default (50); Howard and Methusalem read it from {@code HbmConfig}. */
    public static final int CIWS_HITRATE = 50;

    protected final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    /* Original public rotation/state fields. */
    public double rotationYaw;
    public double rotationPitch;
    /** Client interpolation previous values ({@code lastRotationYaw/Pitch} in the original). */
    public double lastRotationYaw;
    public double lastRotationPitch;
    /** Client approach targets fed by {@link #getUpdateTag()} ({@code syncRotationYaw/Pitch}). */
    public double syncRotationYaw;
    public double syncRotationPitch;
    public boolean isOn;
    public boolean aligned;
    public int searchTimer;
    public long power;
    public boolean targetPlayers = false;
    public boolean targetAnimals = false;
    public boolean targetMobs = true;
    public boolean targetMachines = true;
    @Nullable public Entity target;
    @Nullable public Vec3 tPos;
    public int stattrak;
    /** Original casing countdown and pending casing config (not persisted, like the original). */
    public int casingDelay;
    @Nullable protected SpentCasing cachedCasingConfig;
    /** Client-only interpolation counter of the original; set to 2 by each client tick. */
    protected int turnProgress;

    protected TurretEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Registry id of this turret, used for the GUI/name keys and by the tests. */
    public abstract String turretId();

    /* ------------------------------------------------------------------ ticking */

    public static void serverTick(Level level, BlockPos pos, BlockState state, TurretEntity turret) {
        turret.tick();
    }

    /** Original {@code updateEntity}, server half. The client interpolation is render-only. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.aligned = false;

        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
            this.stattrak++;
        }
        if (this.target != null && !this.entityInLOS(this.target)) this.target = null;

        this.tPos = this.target == null ? null : this.getEntityPos(this.target);

        if (this.isOn() && this.hasPower()) {
            if (this.tPos != null) this.alignTurret();
        } else {
            this.target = null;
            this.tPos = null;
        }

        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
            this.tPos = null;
            this.stattrak++;
        }

        if (this.isOn() && this.hasPower()) {
            this.searchTimer--;
            this.setPower(this.getPower() - this.getConsumption());
            if (this.searchTimer <= 0) {
                this.searchTimer = this.getDecetorInterval();
                if (this.target == null) this.seekNewTarget();
            }
        } else {
            this.searchTimer = 0;
        }

        if (this.aligned) this.updateFiringTick();

        // Library.chargeTEFromItems(slots, 10, power, maxPower), after the firing pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.syncRenderState();

        if (this.usesCasings() && this.casingDelay() > 0) {
            if (this.casingDelay > 0) this.casingDelay--;
            else this.spawnCasing();
        }
        this.setChanged();
    }

    /**
     * Server half of the original {@code networkPackNT(250)} every tick: copies the live
     * rotation into the sync holders and pushes the update tag to tracking clients.
     * Subclass pulses ({@code didJustShoot*} etc.) are cleared by {@link #afterRenderSync()}
     * after the packet has been built, exactly like the original {@code serialize} cleared
     * them after writing.
     */
    public void syncRenderState() {
        if (this.level == null || this.level.isClientSide) return;
        this.syncRotationYaw = this.rotationYaw;
        this.syncRotationPitch = this.rotationPitch;
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        this.afterRenderSync();
    }

    /** Clears this tick's one-shot render pulses after the sync packet was built. */
    protected void afterRenderSync() { }

    /** Extra fields for {@link #getUpdateTag()}, beyond the base {@code serialize} set. */
    protected void writeRenderSync(CompoundTag tag) { }

    /** Reads the extra fields written by {@link #writeRenderSync(CompoundTag)} in {@link #load}. */
    protected void readRenderSync(CompoundTag tag) { }

    /**
     * Client half of the original {@code updateEntity}: last = current, current = sync, with
     * the 360 degree wrap fix on the yaw interpolation. Called by the client ticker only;
     * subclasses override to advance their client-only spin/barrel animations.
     */
    public void clientTick() {
        if (this.level == null) return;
        this.turnProgress = 2;
        this.lastRotationPitch = this.rotationPitch;
        this.lastRotationYaw = this.rotationYaw;
        this.rotationPitch = this.syncRotationPitch;
        this.rotationYaw = this.syncRotationYaw;
        if (Math.abs(this.lastRotationYaw - this.rotationYaw) > Math.PI) {
            if (this.lastRotationYaw < this.rotationYaw) this.lastRotationYaw += Math.PI * 2;
            else this.lastRotationYaw -= Math.PI * 2;
        }
    }

    /**
     * Render origin of the turret model relative to the core block's minimum corner: the centre
     * junction of the port footprint (the original {@code getHorizontalOffset()}), or the block
     * centre for the single-block sentries.
     */
    public Vec3 getRenderOffset() {
        BlockState state = this.getBlockState();
        com.hbm.port.api.multiblock.MultiblockShape shape = null;
        if (state.getBlock() instanceof TurretBaseBlock block) shape = block.shape();
        if (shape == null) return new Vec3(0.5, 0, 0.5);
        Direction facing = state.hasProperty(BlockStateProperties.FACING)
                ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (var cell : shape.cells(facing)) {
            minX = Math.min(minX, cell.relative().getX());
            maxX = Math.max(maxX, cell.relative().getX());
            minZ = Math.min(minZ, cell.relative().getZ());
            maxZ = Math.max(maxZ, cell.relative().getZ());
        }
        return new Vec3((minX + maxX + 1) / 2.0, 0, (minZ + maxZ + 1) / 2.0);
    }

    /** The original {@code getHorizontalOffset()} name for {@link #getRenderOffset()}. */
    public Vec3 getHorizontalOffset() { return this.getRenderOffset(); }

    public abstract void updateFiringTick();

    /* ------------------------------------------------------------------ targeting */

    /** Finds the nearest acceptable target within range and in line of sight. */
    public void seekNewTarget() {
        Vec3 pos = this.getTurretPos();
        double range = this.getDecetorRange();
        AABB area = new AABB(pos.x - range, pos.y - range, pos.z - range, pos.x + range,
                pos.y + range, pos.z + range);

        Entity best = null;
        double closest = range;
        for (Entity entity : this.level.getEntities((Entity) null, area, candidate -> true)) {
            Vec3 delta = this.getEntityPos(entity).subtract(pos);
            double dist = delta.length();
            if (dist > range) continue;
            if (!this.entityAcceptableTarget(entity)) continue;
            if (!this.entityInLOS(entity)) continue;
            if (dist < closest) {
                closest = dist;
                best = entity;
            }
        }

        this.target = best;
        if (best != null) this.tPos = this.getEntityPos(best);
    }

    /** Original {@code entityAcceptableTarget}: the four target flags and the blacklist rules. */
    public boolean entityAcceptableTarget(Entity e) {
        if (e.isRemoved() || !e.isAlive()) return false;

        List<String> whitelist = this.getWhitelist();
        if (whitelist != null) {
            if (e instanceof Player player) {
                if (whitelist.contains(player.getDisplayName().getString())) return false;
            } else if (e instanceof LivingEntity living) {
                String custom = living.getCustomName() == null ? "" : living.getCustomName().getString();
                if (whitelist.contains(custom)) return false;
            }
        }

        if (this.targetAnimals) {
            if (e instanceof Animal || e instanceof WaterAnimal || e instanceof AmbientCreature) return true;
            if (e instanceof AbstractVillager) return true;
            if (e instanceof AbstractGolem) return true;
        }

        if (this.targetMobs) {
            if (e instanceof EnderDragon) return false;
            if (e instanceof EnderDragonPart) return true;
            if (e instanceof Enemy) return true;
        }

        if (this.targetMachines) {
            if (e instanceof MissileEntity missile) return missile.getDeltaMovement().y < 0;
            if (e instanceof AbstractMinecart) return true;
            if (e instanceof EntityRailCarBase) return true;
            if (e instanceof com.hbm.port.entity.mob2.EntityBomber) return true;
            if (e instanceof ArtilleryShellEntity) return true;
            if (e instanceof ArtilleryRocketEntity) return true;
        }

        if (this.targetPlayers) {
            if (e instanceof FakePlayer) return false;
            if (e instanceof Player) return true;
        }

        return false;
    }

    /** Original {@code entityInLOS}: grace, range, swivel range and an opaque ray. */
    public boolean entityInLOS(Entity e) {
        if (e.isRemoved() || !e.isAlive()) return false;
        if (!this.hasThermalVision() && e instanceof LivingEntity living
                && living.hasEffect(MobEffects.INVISIBILITY)) return false;

        Vec3 pos = this.getTurretPos();
        Vec3 ent = this.getEntityPos(e);
        Vec3 delta = ent.subtract(pos);
        double length = delta.length();
        if (length < this.getDecetorGrace() || length > this.getDecetorRange() * 1.1) return false;

        double pitchDeg = Math.toDegrees(Math.asin(delta.normalize().y));
        if (pitchDeg < -this.getTurretDepression() || pitchDeg > this.getTurretElevation()) return false;

        return !this.isObstructed(ent, pos);
    }

    /** {@code Library.isObstructedOpaque}. */
    protected boolean isObstructed(Vec3 from, Vec3 to) {
        BlockHitResult hit = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, null));
        return hit.getType() != HitResult.Type.MISS;
    }

    /* ------------------------------------------------------------------ rotation */

    protected void alignTurret() {
        if (this.tPos != null) this.turnTowards(this.tPos);
    }

    public void turnTowards(Vec3 ent) {
        Vec3 pos = this.getTurretPos();
        Vec3 delta = ent.subtract(pos);
        double targetPitch = Math.asin(delta.y / delta.length());
        double targetYaw = -Math.atan2(delta.x, delta.z);
        this.turnTowardsAngle(targetPitch, targetYaw);
    }

    /** Original {@code turnTowardsAngle}, including the shortest-way yaw direction and the snap. */
    public void turnTowardsAngle(double targetPitch, double targetYaw) {
        double turnYaw = Math.toRadians(this.getTurretYawSpeed());
        double turnPitch = Math.toRadians(this.getTurretPitchSpeed());
        double pi2 = Math.PI * 2;

        if (Math.abs(this.rotationPitch - targetPitch) < turnPitch
                || Math.abs(this.rotationPitch - targetPitch) > pi2 - turnPitch) {
            this.rotationPitch = targetPitch;
        } else if (targetPitch > this.rotationPitch) {
            this.rotationPitch += turnPitch;
        } else {
            this.rotationPitch -= turnPitch;
        }

        double deltaYaw = (targetYaw - this.rotationYaw) % pi2;
        int dir = 0;
        if (deltaYaw < -Math.PI) {
            dir = 1;
        } else if (deltaYaw < 0) {
            dir = -1;
        } else if (deltaYaw > Math.PI) {
            dir = -1;
        } else if (deltaYaw > 0) {
            dir = 1;
        }

        if (Math.abs(this.rotationYaw - targetYaw) < turnYaw
                || Math.abs(this.rotationYaw - targetYaw) > pi2 - turnYaw) {
            this.rotationYaw = targetYaw;
        } else {
            this.rotationYaw += turnYaw * dir;
        }

        double deltaPitch = targetPitch - this.rotationPitch;
        deltaYaw = targetYaw - this.rotationYaw;
        double deltaAngle = Math.sqrt(deltaYaw * deltaYaw + deltaPitch * deltaPitch);

        this.rotationYaw = this.rotationYaw % pi2;
        this.rotationPitch = this.rotationPitch % pi2;

        if (deltaAngle <= Math.toRadians(this.getAcceptableInaccuracy())) this.aligned = true;
    }

    /** The pivot point of the turret: block centre at the original height offset. */
    public Vec3 getTurretPos() {
        return new Vec3(this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + this.getHeightOffset(),
                this.worldPosition.getZ() + 0.5D);
    }

    /** Original {@code getEntityPos}: entity centre, minus the passenger offset. */
    public Vec3 getEntityPos(Entity e) {
        return new Vec3(e.getX(), e.getY() + e.getBbHeight() * 0.5D - e.getMyRidingOffset(), e.getZ());
    }

    /* ------------------------------------------------------------------ firing */

    /** Original {@code spawnBullet}: a turret-angle MK4 projectile at the muzzle. */
    public void spawnBullet(BulletConfig bullet) {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(this.getBarrelLength(), 0, 0)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5));

        BulletMK4Entity projectile = new BulletMK4Entity(this.level, bullet,
                this.getBaseDamage() * bullet.damageMult, bullet.spread,
                (float) this.rotationYaw, (float) this.rotationPitch);
        projectile.setPos(pos.x + vec.x, pos.y + vec.y, pos.z + vec.z);
        this.level.addFreshEntity(projectile);

        if (this.usesCasings()) {
            if (this.casingDelay() == 0) {
                this.spawnCasing();
            } else {
                this.casingDelay = this.casingDelay();
            }
        }
    }

    public abstract float getBaseDamage();

    /** Original {@code conusmeAmmo}: the first matching ammo slot loses one item. */
    public void consumeAmmo(BulletConfig bullet) {
        if (bullet.getAmmoItem() == null) return;
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            ItemStack stack = this.items.get(slot);
            if (!stack.isEmpty() && stack.is(bullet.getAmmoItem())) {
                this.removeItem(slot, 1);
                return;
            }
        }
        this.setChanged();
    }

    /** Original {@code getFirstConfigLoaded}: slot order first, config order second. */
    @Nullable
    public BulletConfig getFirstConfigLoaded() {
        List<BulletConfig> list = this.getAmmoList();
        if (list == null || list.isEmpty()) return null;
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) continue;
            for (BulletConfig config : list) {
                if (config.getAmmoItem() != null && stack.is(config.getAmmoItem())) return config;
            }
        }
        return null;
    }

    @Nullable
    public abstract List<BulletConfig> getAmmoList();

    /** Original {@code getWhitelist}: null without a chip, otherwise the chip's name list. */
    @Nullable
    public List<String> getWhitelist() {
        ItemStack stack = this.items.get(SLOT_CHIP);
        if (!stack.isEmpty() && stack.getItem() == TurretRegistration.TURRET_CHIP.get()) {
            String[] array = ItemTurretBiometry.getNames(stack);
            if (array == null) return new ArrayList<>();
            return Arrays.asList(array);
        }
        return null;
    }

    /** Original {@code addName}: appends to the chip in slot 0, no-op without one. */
    public void addName(String name) {
        ItemStack stack = this.items.get(SLOT_CHIP);
        if (!stack.isEmpty() && stack.getItem() == TurretRegistration.TURRET_CHIP.get()) {
            ItemTurretBiometry.addName(stack, name);
            this.setChanged();
        }
    }

    /** Original {@code removeName}: removes one entry from the chip's name list. */
    public void removeName(int index) {
        ItemStack stack = this.items.get(SLOT_CHIP);
        if (!stack.isEmpty() && stack.getItem() == TurretRegistration.TURRET_CHIP.get()) {
            String[] array = ItemTurretBiometry.getNames(stack);
            if (array == null) return;
            List<String> names = new ArrayList<>(Arrays.asList(array));
            ItemTurretBiometry.clearNames(stack);
            if (index >= 0 && index < names.size()) names.remove(index);
            for (String name : names) ItemTurretBiometry.addName(stack, name);
            this.setChanged();
        }
    }

    /** Original {@code IControlReceiver.receiveControl}: {@code name} adds, {@code del} removes. */
    public void receiveControl(CompoundTag data) {
        if (data.contains("del")) {
            this.removeName(data.getInt("del"));
        } else if (data.contains("name")) {
            this.addName(data.getString("name"));
        }
    }

    /** Original {@code TileEntityMachineBase.isUseableByPlayer}: 12 block range and self check. */
    public boolean hasPermission(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 12D * 12D;
    }

    /* ------------------------------------------------------------------ casings */

    public boolean usesCasings() { return false; }
    public int casingDelay() { return 0; }
    protected Vec3 getCasingSpawnPos() { return this.getTurretPos(); }
    @Nullable protected CasingEjector getEjector() { return null; }

    /** Original {@code spawnCasing}: sends the casing aux payload and clears the pending config. */
    protected void spawnCasing() {
        if (this.cachedCasingConfig == null || this.level == null) return;
        CasingEjector ejector = this.getEjector();
        Vec3 spawn = this.getCasingSpawnPos();
        TurretCasings.spawnCasing(this.level, this.cachedCasingConfig, ejector,
                spawn.x, spawn.y, spawn.z, (float) -this.rotationPitch, (float) this.rotationYaw);
        this.cachedCasingConfig = null;
    }

    /* Original TileEntityTurretBaseNT RoR command surface. */

    public String[] getFunctionInfo() {
        return new String[]{
                "FUN:setactive!active (0 or 1)",
                "FUN:targetplayers!enabled (0 or 1)",
                "FUN:targetanimals!enabled (0 or 1)",
                "FUN:targetmobs!enabled (0 or 1)",
                "FUN:targetmachines!enabled (0 or 1)",
                "FUN:addwhitelist!name",
                "FUN:removewhitelist!name"
        };
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if ("FUN:setactive".equals(name) && params.length > 0) {
            try { this.isOn = Integer.parseInt(params[0]) == 1; this.setChanged(); } catch (NumberFormatException ignored) { }
        }
        if ("FUN:targetplayers".equals(name) && params.length > 0) {
            try { this.targetPlayers = Integer.parseInt(params[0]) == 1; this.setChanged(); } catch (NumberFormatException ignored) { }
        }
        if ("FUN:targetanimals".equals(name) && params.length > 0) {
            try { this.targetAnimals = Integer.parseInt(params[0]) == 1; this.setChanged(); } catch (NumberFormatException ignored) { }
        }
        if ("FUN:targetmobs".equals(name) && params.length > 0) {
            try { this.targetMobs = Integer.parseInt(params[0]) == 1; this.setChanged(); } catch (NumberFormatException ignored) { }
        }
        if ("FUN:targetmachines".equals(name) && params.length > 0) {
            try { this.targetMachines = Integer.parseInt(params[0]) == 1; this.setChanged(); } catch (NumberFormatException ignored) { }
        }
        if ("FUN:addwhitelist".equals(name) && params.length > 0) {
            String playerName = params[0];
            List<String> whitelist = this.getWhitelist();
            if (whitelist != null) {
                if (!whitelist.contains(playerName)) this.addName(playerName);
                this.setChanged();
            }
        }
        if ("FUN:removewhitelist".equals(name) && params.length > 0) {
            String playerName = params[0];
            List<String> whitelist = this.getWhitelist();
            if (whitelist != null) {
                if (whitelist.contains(playerName)) this.removeName(whitelist.indexOf(playerName));
                this.setChanged();
            }
        }
    }

    /** {@code attackEntityFromIgnoreIFrame}: a failed hit retries with the previous damage added. */
    protected boolean attackIgnoreIFrame(Entity victim, DamageSource source, float damage) {
        if (!(victim instanceof LivingEntity living)) return victim.hurt(source, damage);
        if (living.hurt(source, damage)) return true;
        // Original: within the second half of the i-frame window the hit was repeated with the
        // previous damage added. 1.20.1 hides lastHurt, so the port clears the window instead and
        // repeats the hit at full damage; the effective damage per cycle is the same.
        if (living.invulnerableTime > living.invulnerableDuration / 2) {
            living.invulnerableTime = 0;
            return living.hurt(source, damage);
        }
        return false;
    }

    /* ------------------------------------------------------------------ values */

    public double getAcceptableInaccuracy() { return 5D; }
    public double getTurretYawSpeed() { return 4.5D; }
    public double getTurretPitchSpeed() { return 3D; }
    public double getTurretDepression() { return 30D; }
    public double getTurretElevation() { return 30D; }
    public int getDecetorInterval() { return 10; }
    public double getDecetorRange() { return 32D; }
    public double getDecetorGrace() { return 3D; }
    public double getHeightOffset() { return 1.5D; }
    public double getBarrelLength() { return 1D; }
    public boolean hasThermalVision() { return true; }

    public boolean isOn() { return this.isOn; }
    public long getConsumption() { return 100L; }
    public boolean hasPower() { return this.getPower() >= this.getConsumption(); }
    public int getPowerScaled(int scale) {
        return this.getMaxPower() <= 0 ? 0 : (int) (this.power * scale / this.getMaxPower());
    }

    /* ------------------------------------------------------------------ energy */

    @Override public abstract long getMaxPower();
    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public boolean isLoaded() { return !this.isRemoved(); }

    /* ------------------------------------------------------------------ inventory */

    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public boolean isEmpty() {
        for (ItemStack stack : this.items) if (!stack.isEmpty()) return false;
        return true;
    }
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
    @Override public boolean stillValid(Player player) { return this.hasPermission(player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }
    /** Original {@code isItemValidForSlot} returns true for every slot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }

    /** Original {@code getAccessibleSlotsFromSide}: the nine ammo slots. */
    @Override public int[] getSlotsForFace(Direction side) {
        return new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9};
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return true; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    /* ------------------------------------------------------------------ persistence */

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.isOn = tag.getBoolean("isOn");
        this.targetPlayers = tag.getBoolean("targetPlayers");
        this.targetAnimals = tag.getBoolean("targetAnimals");
        this.targetMobs = tag.getBoolean("targetMobs");
        this.targetMachines = tag.getBoolean("targetMachines");
        this.stattrak = tag.getInt("stattrak");
        this.loadTurret(tag);
        // Client sync channels (absent from the disk save, like the original serialize set):
        // rotation lands in the sync holders only; clientTick() approaches it from rotation.
        if (tag.contains("rotationYaw")) {
            this.syncRotationYaw = tag.getDouble("rotationYaw");
            this.syncRotationPitch = tag.getDouble("rotationPitch");
        }
        if (tag.contains("hasTPos")) {
            this.tPos = tag.getBoolean("hasTPos")
                    ? new Vec3(tag.getDouble("tPosX"), tag.getDouble("tPosY"), tag.getDouble("tPosZ")) : null;
        }
        this.readRenderSync(tag);
    }

    /**
     * The original {@code serialize} set (rotation, target position, power, flags) layered on
     * the persistent save tag, pushed every server tick by {@link #syncRenderState()}.
     */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putDouble("rotationYaw", this.rotationYaw);
        tag.putDouble("rotationPitch", this.rotationPitch);
        tag.putBoolean("hasTPos", this.tPos != null);
        if (this.tPos != null) {
            tag.putDouble("tPosX", this.tPos.x);
            tag.putDouble("tPosY", this.tPos.y);
            tag.putDouble("tPosZ", this.tPos.z);
        }
        this.writeRenderSync(tag);
        return tag;
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("targetPlayers", this.targetPlayers);
        tag.putBoolean("targetAnimals", this.targetAnimals);
        tag.putBoolean("targetMobs", this.targetMobs);
        tag.putBoolean("targetMachines", this.targetMachines);
        tag.putInt("stattrak", this.stattrak);
        this.saveTurret(tag);
    }

    /** Subclass NBT, mirroring the original {@code readFromNBT}/{@code writeToNBT} overrides. */
    protected void loadTurret(CompoundTag tag) { }
    protected void saveTurret(CompoundTag tag) { }

    /* ------------------------------------------------------------------ gui */

    /** {@code container.hbm.turret_<id>}; the Howard Damaged turret has no GUI at all. */
    public Component getDisplayName() {
        return Component.translatable("container.hbm." + this.turretId());
    }

    /** Index of the original GUI texture: base, friendly, cannon, richard, howard, damaged, maxwell. */    public int textureIndex() {
        return switch (this.turretId()) {
            case "turret_friendly" -> 1;
            case "turret_jeremy" -> 2;
            case "turret_richard" -> 3;
            case "turret_howard" -> 4;
            case "turret_howard_damaged" -> 5;
            case "turret_maxwell" -> 6;
            case "turret_arty" -> 7;
            case "turret_himars" -> 8;
            case "turret_tauon" -> 9;
            case "turret_fritz" -> 10;
            case "turret_sentry" -> 11;
            default -> 0;
        };
    }

    /** The turret's current mode index, 0 for every turret without modes. */
    public int modeIndex() { return 0; }

    /** The menu's synced view: power, four target flags, texture index and max power. */
    public ContainerData containerData() {
        return new ContainerData() {
            @Override public int get(int index) {
                int p = (int) Math.min(TurretEntity.this.getMaxPower(), Math.max(0L, TurretEntity.this.power));
                int max = (int) Math.min(Integer.MAX_VALUE, TurretEntity.this.getMaxPower());
                return switch (index) {
                    case 0 -> ShortSync.low(p);
                    case 1 -> ShortSync.high(p);
                    case 2 -> TurretEntity.this.isOn() ? 1 : 0;
                    case 3 -> TurretEntity.this.targetPlayers ? 1 : 0;
                    case 4 -> TurretEntity.this.targetAnimals ? 1 : 0;
                    case 5 -> TurretEntity.this.targetMobs ? 1 : 0;
                    case 6 -> TurretEntity.this.targetMachines ? 1 : 0;
                    case 7 -> TurretEntity.this.textureIndex();
                    case 8 -> ShortSync.low(max);
                    case 9 -> ShortSync.high(max);
                    case 10 -> TurretEntity.this.modeIndex();
                    case 11 -> TurretEntity.this instanceof TurretFritzEntity fritz ? fritz.tank.getFill() : 0;
                    case 12 -> TurretEntity.this instanceof TurretFritzEntity fritz ? fritz.tank.getTankType().getId() : 0;
                    case 13 -> TurretEntity.this.stattrak;
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return 14; }
        };
    }

    public List<BulletConfig> ammoTypesForDisplay() {
        List<BulletConfig> list = this.getAmmoList();
        return list == null ? new ArrayList<>() : list;
    }

    /* ------------------------------------------------------------------ ComputerPeripheral (original OC surface) */

    @Override public String componentName() { return "ntm_turret"; }

    @Override
    public String[] methods() {
        return new String[]{
                "setActive", "isActive", "getEnergyInfo", "getWhitelisted", "addWhitelist",
                "removeWhitelist", "setTargeting", "getTargeting", "hasTarget", "getAngle",
                "isAligned", "getPos"};
    }

    @Override
    public Object[] invoke(String method, ComputerPeripheral.Arguments args) throws Exception {
        switch (method) {
            case "setActive":
                this.isOn = args.checkBoolean(0);
                return new Object[]{};
            case "isActive":
                return new Object[]{this.isOn};
            case "getEnergyInfo":
                return new Object[]{this.getPower(), this.getMaxPower()};
            case "getWhitelisted":
                if (!this.items.get(SLOT_CHIP).isEmpty()
                        && this.items.get(SLOT_CHIP).getItem() == TurretRegistration.TURRET_CHIP.get()) {
                    return new Object[]{ItemTurretBiometry.getNames(this.items.get(SLOT_CHIP))};
                }
                return new Object[]{};
            case "addWhitelist": {
                String name = args.checkString(0);
                if (this.getWhitelist() != null && this.getWhitelist().contains(name)) {
                    return new Object[]{false};
                }
                this.addName(name);
                return new Object[]{true};
            }
            case "removeWhitelist": {
                List<String> names = this.getWhitelist();
                String name = args.checkString(0);
                if (names == null || !names.contains(name)) return new Object[]{false};
                this.removeName(names.indexOf(name));
                return new Object[]{true};
            }
            case "setTargeting":
                this.targetPlayers = args.checkBoolean(0);
                this.targetAnimals = args.checkBoolean(1);
                this.targetMobs = args.checkBoolean(2);
                this.targetMachines = args.checkBoolean(3);
                return new Object[]{};
            case "getTargeting":
                return new Object[]{this.targetPlayers, this.targetAnimals, this.targetMobs,
                        this.targetMachines};
            case "hasTarget":
                return new Object[]{this.target != null};
            case "getAngle":
                return new Object[]{Math.toDegrees(this.rotationPitch), Math.toDegrees(this.rotationYaw)};
            case "isAligned":
                return new Object[]{this.aligned};
            case "getPos":
                return new Object[]{this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ()};
            default:
                throw new NoSuchMethodException();
        }
    }
}
