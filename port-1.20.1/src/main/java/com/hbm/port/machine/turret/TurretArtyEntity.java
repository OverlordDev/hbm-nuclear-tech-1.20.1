package com.hbm.port.machine.turret;

import com.hbm.port.api.rtty.ROR;
import com.hbm.port.machine.turret.Turret2Ammo.Shell;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretArty}: "Greg", the 16" artillery turret with three modes.
 *
 * <p>Exact values: max power 100,000, barrel length 9, zero acceptable inaccuracy (it must be
 * perfectly aligned), pivot 3 blocks above the block, yaw 1 deg/t, pitch 0.5 deg/t, depression 30,
 * elevation 90, artillery mode range 3,000 / grace 250 / detector interval 200 / 300 tick cycle /
 * v0 50 with the high arc, cannon mode range 250 / grace 32 / interval 20 / line-of-sight check /
 * 40 tick cycle / v0 20 with the low arc, manual mode 3,000 range with the 40 tick cycle. The
 * alignment solves the ballistic pitch from {@code v0} and {@code g = 9.81 * 0.05} after
 * compensating the nine block barrel - both copied verbatim, including the {@code upperLower} sign
 * that selects the high or low solution.</p>
 *
 * <p>The shell is a real {@link ArtilleryShellEntity} at the muzzle with the original velocity and
 * the int-cast target coordinates; the whistle flag is set outside cannon mode. Ammunition is the
 * twelve {@code ammo_arty} shells, scanned in slot order. Casings, the muzzle particle packet and
 * the fire sound are not ported.</p>
 */
public class TurretArtyEntity extends TurretArtilleryEntity {
    public static final long MAX_POWER = 100_000L;
    /** {@code TileEntityTurretArty.getBarrelLength}. */
    public static final double BARREL = 9D;
    /** {@code getHeightOffset}. */
    public static final double PIVOT = 3D;
    /** {@code getV0} in artillery / cannon mode. */
    public static final double V0_ARTILLERY = 50D;
    public static final double V0_CANNON = 20D;
    /** The 300 / 40 tick firing cycle of {@code updateFiringTick}. */
    public static final int DELAY_ARTILLERY = 300;
    public static final int DELAY_CANNON = 40;

    public int timer;
    /** Original client-only barrel recoil position (0..1). */
    public double barrelPos;
    public double lastBarrelPos;
    public boolean retracting;
    /** Server one-shot pulse, synced then cleared like the original {@code serialize}. */
    public boolean didJustShoot;

    /** Original client {@code updateEntity}: +0.5/t retract, -0.05/t push. */
    @Override public void clientTick() {
        super.clientTick();
        this.lastBarrelPos = this.barrelPos;
        if (this.retracting) {
            this.barrelPos += 0.5;
            if (this.barrelPos >= 1) this.retracting = false;
        } else {
            this.barrelPos -= 0.05;
            if (this.barrelPos < 0) this.barrelPos = 0;
        }
    }

    @Override protected void writeRenderSync(net.minecraft.nbt.CompoundTag tag) {
        tag.putBoolean("didJustShoot", this.didJustShoot);
    }
    @Override protected void readRenderSync(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("didJustShoot")) this.retracting = tag.getBoolean("didJustShoot");
    }
    @Override protected void afterRenderSync() { this.didJustShoot = false; }

    public TurretArtyEntity(BlockPos pos, BlockState state) {
        this(Turret2Registration.TURRET_ARTY_ENTITY.get(), pos, state);
    }

    public TurretArtyEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_arty"; }
    /** {@code getAmmoList} returns an empty list: the shells are not {@code BulletConfig}s. */
    @Override public List<BulletConfig> getAmmoList() { return List.of(); }

    @Override
    public void runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ("FUN:setmode".equals(name) && params.length == 1) {
            this.mode = (short) ROR.parseInt(params[0], 0, 2);
            this.setChanged();
        }
    }

    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getBarrelLength() { return BARREL; }
    @Override public double getAcceptableInaccuracy() { return 0D; }
    @Override public double getHeightOffset() { return PIVOT; }
    @Override public double getTurretYawSpeed() { return 1D; }
    @Override public double getTurretPitchSpeed() { return 0.5D; }
    @Override public double getTurretDepression() { return 30D; }
    @Override public double getTurretElevation() { return 90D; }
    @Override public float getBaseDamage() { return 0F; }

    @Override public double getDecetorRange() {
        return this.mode == MODE_CANNON ? 250D : 3_000D;
    }
    @Override public double getDecetorGrace() {
        return this.mode == MODE_CANNON ? 32D : 250D;
    }
    @Override public int getDecetorInterval() {
        return this.mode == MODE_CANNON ? 20 : 200;
    }
    @Override public boolean doLOSCheck() { return this.mode == MODE_CANNON; }

    /** {@code TileEntityTurretArty.getV0}. */
    public double getV0() { return this.mode == MODE_CANNON ? V0_CANNON : V0_ARTILLERY; }

    /** {@code getShellLoaded}: the first {@code ammo_arty} stack in slots 1..9. */
    @Nullable
    public ItemStack getShellLoaded() {
        return this.firstAmmoOf(item -> Turret2Ammo.shellOf(item) != null);
    }

    /** {@code TileEntityTurretArty.alignTurret}: ballistic pitch with barrel compensation. */
    @Override
    protected void alignTurret() {
        if (this.tPos == null) return;
        Vec3 pos = this.getTurretPos();
        Vec3 barrel = new Vec3(this.getBarrelLength(), 0D, 0D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));
        pos = pos.add(barrel);

        Vec3 delta = this.tPos.subtract(pos);
        double targetYaw = -Math.atan2(delta.x, delta.z);
        double x = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double y = delta.y;
        double v0 = this.getV0();
        double v02 = v0 * v0;
        double g = 9.81D * 0.05D;
        double upperLower = this.mode == MODE_CANNON ? -1D : 1D;
        double targetPitch = Math.atan((v02 + Math.sqrt(v02 * v02
                - g * (g * x * x + 2D * y * v02)) * upperLower) / (g * x));
        this.turnTowardsAngle(targetPitch, targetYaw);
    }

    @Override
    public void updateFiringTick() {
        this.timer++;
        int delay = this.mode == MODE_ARTILLERY ? DELAY_ARTILLERY : DELAY_CANNON;
        if (this.timer % delay != 0) return;

        ItemStack loaded = this.getShellLoaded();
        if (loaded != null) {
            this.spawnShell(loaded);
            this.consumeAmmoItem(loaded.getItem());
            HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), "turret.jeremy_fire", 25.0F, 1.0F);
        }
        this.consumeManualTarget();
    }

    /** {@code TileEntityTurretArty.spawnShell}. */
    public ArtilleryShellEntity spawnShell(ItemStack stack) {
        Shell shell = Turret2Ammo.shellOf(stack.getItem());
        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(this.getBarrelLength(), 0D, 0D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));

        ArtilleryShellEntity projectile = new ArtilleryShellEntity(this.level);
        projectile.setType(shell == null ? 0 : shell.meta);
        projectile.setPos(pos.x + vec.x, pos.y + vec.y, pos.z + vec.z);
        projectile.setThrowableHeading(vec.x, vec.y, vec.z, (float) this.getV0(), 0F);
        if (this.tPos != null) {
            projectile.setTarget((int) this.tPos.x, (int) this.tPos.y, (int) this.tPos.z);
        }
        if (shell != null && shell.meta == Turret2Ammo.SHELL_CARGO && stack.hasTag()
                && stack.getTag().contains("cargo")) {
            projectile.setCargo(ItemStack.of(stack.getTag().getCompound("cargo")));
        }
        if (this.mode != MODE_CANNON) projectile.setWhistle(true);
        this.didJustShoot = true;
        this.level.addFreshEntity(projectile);
        return projectile;
    }

    @Override protected void loadTurret(CompoundTag tag) { this.mode = tag.getShort("mode"); }
    @Override protected void saveTurret(CompoundTag tag) { tag.putShort("mode", this.mode); }
}
