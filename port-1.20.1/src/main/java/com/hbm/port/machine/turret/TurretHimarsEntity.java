package com.hbm.port.machine.turret;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.machine.turret.Turret2Ammo.Pod;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretHIMARS}: "Henry", the guided rocket artillery turret.
 *
 * <p>Exact values: max power 1,000,000, barrel length 0.5, firing inaccuracy 5 (the original comment
 * is "they're guided missiles so who gives a shit"), pivot 5, range 5,000, grace 250, yaw 1, pitch
 * 0.5, no line-of-sight check (the height rule of the artillery base applies), a fixed 45 degree
 * launch pitch and a 40 tick launch cycle.</p>
 *
 * <p>The loading cycle is the original crane: while the turret has no rocket or the crane is still
 * lowering, it levels the barrel, moves {@code crane} by 0.0125 per aligned tick, and at
 * {@code crane >= 1} pulls one spare pod out of slots 1..9 and sets {@code ammo} to the pod's
 * {@code amount} (six for a sixfold pod, one for a single pod). One rocket leaves the pod per
 * 40 tick cycle, so a sixfold pod is a six rocket salvo. Rockets are
 * {@link ArtilleryRocketEntity}s spawned at the muzzle with the original speed 25 and either the
 * current entity target or the queued position.</p>
 */
public class TurretHimarsEntity extends TurretArtilleryEntity {
    public static final long MAX_POWER = 1_000_000L;
    public static final double BARREL = 0.5D;
    public static final double PIVOT = 5D;
    public static final short MODE_AUTO = 0;
    public static final short MODE_MANUAL = 1;
    public static final int CYCLE = 40;
    /** {@code TileEntityTurretHIMARS.crane} step. */
    public static final float CRANE_STEP = 0.0125F;

    public int typeLoaded = -1;
    public int ammo;
    public float crane;
    /** Original client interpolation value for {@link #crane}. */
    public float lastCrane;
    public int timer;

    @Override protected void writeRenderSync(net.minecraft.nbt.CompoundTag tag) {
        tag.putFloat("crane", this.crane);
    }
    @Override protected void readRenderSync(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("crane")) {
            // The original captured lastCrane at the head of its client update; capturing the
            // outgoing value here gives the same one-tick interpolation window in the port.
            this.lastCrane = this.crane;
            this.crane = tag.getFloat("crane");
        }
    }

    public TurretHimarsEntity(BlockPos pos, BlockState state) {
        this(Turret2Registration.TURRET_HIMARS_ENTITY.get(), pos, state);
    }

    public TurretHimarsEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.mode = MODE_AUTO;
    }

    @Override public String turretId() { return "turret_himars"; }
    @Override public List<BulletConfig> getAmmoList() { return List.of(); }

    @Override
    public void runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ("FUN:setmanual".equals(name) && params.length == 1) {
            this.mode = (short) ROR.parseInt(params[0], 0, 1);
            this.setChanged();
        }
    }

    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getBarrelLength() { return BARREL; }
    @Override public double getAcceptableInaccuracy() { return 5D; }
    @Override public double getHeightOffset() { return PIVOT; }
    @Override public double getDecetorRange() { return 5_000D; }
    @Override public double getDecetorGrace() { return 250D; }
    @Override public double getTurretYawSpeed() { return 1D; }
    @Override public double getTurretPitchSpeed() { return 0.5D; }
    @Override public boolean doLOSCheck() { return false; }
    @Override public float getBaseDamage() { return 0F; }

    public boolean hasAmmo() { return this.typeLoaded >= 0 && this.ammo > 0; }

    /** {@code getSpareRocket}: the pod id in the first matching ammo slot, -1 when empty. */
    public int getSpareRocket() {
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            var stack = this.items.get(slot);
            if (stack.isEmpty()) continue;
            Pod pod = Turret2Ammo.podOf(stack.getItem());
            if (pod != null) return pod.meta;
        }
        return -1;
    }

    /** {@code TileEntityTurretHIMARS.alignTurret}: yaw only, the launch pitch is fixed. */
    @Override
    protected void alignTurret() {
        if (this.tPos == null) return;
        Vec3 pos = this.getTurretPos();
        Vec3 delta = this.tPos.subtract(pos);
        double targetYaw = -Math.atan2(delta.x, delta.z);
        this.turnTowardsAngle(Math.PI / 4D, targetYaw);
    }

    /** {@code TileEntityTurretHIMARS.updateEntity}, including the crane loading cycle. */
    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.mode == MODE_MANUAL) {
            if (!this.targetQueue.isEmpty()) this.tPos = this.targetQueue.get(0);
        } else {
            this.targetQueue.clear();
        }

        this.aligned = false;

        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
            this.stattrak++;
        }
        if (this.target != null && this.mode != MODE_MANUAL && !this.entityInLOS(this.target)) {
            this.target = null;
        }
        if (this.target != null) {
            this.tPos = this.getEntityPos(this.target);
        } else if (this.mode != MODE_MANUAL) {
            this.tPos = null;
        }

        if (this.isOn() && this.hasPower()) {
            if (!this.hasAmmo() || this.crane > 0F) {
                this.turnTowardsAngle(0D, this.rotationYaw);
                if (this.aligned) {
                    if (this.hasAmmo()) {
                        this.crane -= CRANE_STEP;
                    } else {
                        this.crane += CRANE_STEP;
                        if (this.crane >= 1F) this.loadSparePod();
                    }
                }
                this.crane = Mth.clamp(this.crane, 0F, 1F);
            } else if (this.tPos != null) {
                this.alignTurret();
            }
        } else {
            this.target = null;
            this.tPos = null;
        }

        if (!this.isOn()) this.targetQueue.clear();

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
                if (this.target == null && this.mode != MODE_MANUAL) this.seekNewTarget();
            }
        } else {
            this.searchTimer = 0;
        }

        if (this.aligned && this.crane <= 0F) this.updateFiringTick();

        // Library.chargeTEFromItems(slots, 10, power, maxPower), after the firing pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.syncRenderState();
        this.setChanged();
    }

    /** {@code if(this.crane >= 1F) { int available = this.getSpareRocket(); ... }}. */
    private void loadSparePod() {
        int available = this.getSpareRocket();
        if (available < 0) return;
        Pod pod = Turret2Ammo.podById(available);
        if (pod == null || pod.item == null) return;
        this.typeLoaded = available;
        this.ammo = pod.amount;
        this.consumeAmmoItem(pod.item);
    }

    @Override
    public void updateFiringTick() {
        this.timer++;
        if (this.timer % CYCLE != 0) return;
        if (this.hasAmmo() && this.tPos != null) {
            this.spawnShell(this.typeLoaded);
            this.ammo--;
            HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), "weapon.rocketFlame", 25.0F, 1.0F);
        }
        this.consumeManualTarget();
    }

    /** {@code TileEntityTurretHIMARS.spawnShell}. */
    public ArtilleryRocketEntity spawnShell(int type) {
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(this.getBarrelLength(), 0D, 0D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));

        ArtilleryRocketEntity projectile = new ArtilleryRocketEntity(this.level);
        projectile.setType(type);
        projectile.setPos(pos.x + vec.x, pos.y + vec.y, pos.z + vec.z);
        projectile.setThrowableHeading(vec.x, vec.y, vec.z, 25F, 0F);
        if (this.target != null) {
            projectile.setTarget(this.target);
        } else if (this.tPos != null) {
            projectile.setTarget(this.tPos.x, this.tPos.y, this.tPos.z);
        }
        this.level.addFreshEntity(projectile);
        return projectile;
    }

    @Override
    protected void loadTurret(CompoundTag tag) {
        super.loadTurret(tag);
        this.mode = tag.getShort("mode");
        this.typeLoaded = tag.getShort("type");
        this.ammo = tag.getInt("ammo");
    }

    @Override
    protected void saveTurret(CompoundTag tag) {
        super.saveTurret(tag);
        tag.putShort("mode", this.mode);
        tag.putInt("type", this.typeLoaded);
        tag.putInt("ammo", this.ammo);
    }

    @Nullable public Pod getLoadedPod() { return Turret2Ammo.podById(this.typeLoaded); }
}
