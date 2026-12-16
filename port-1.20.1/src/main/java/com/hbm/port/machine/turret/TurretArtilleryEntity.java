package com.hbm.port.machine.turret;
import com.hbm.port.api.energy.BatterySlots;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.turret.TileEntityTurretBaseArtillery}: the mode-aware tick, the
 * target queue and the alternate line-of-sight rule of the two artillery turrets.
 *
 * <p>Transferred exactly: the {@code targetQueue} that manual mode fires from, the
 * {@code doLOSCheck} switch, the "no line of sight" rule that only requires the impact position to
 * be above the terrain surface of the target's column, the mode-dependent search interval and the
 * double alignment pass of the original {@code updateEntity} (which re-reads a dead target after
 * aiming, exactly like the 1.7.10 code did).</p>
 *
 * <p>Implements the original radar command receiver ({@link RadarCommandReceiver}) feeding the
 * target queue through {@link #enqueueTarget}; the OpenComputers callbacks are exposed through
 * {@link com.hbm.port.api.rtty.ComputerPeripheral}.</p>
 */
public abstract class TurretArtilleryEntity extends TurretEntity implements RadarCommandReceiver {
    public static final short MODE_ARTILLERY = 0;
    public static final short MODE_CANNON = 1;
    public static final short MODE_MANUAL = 2;

    /** Original {@code protected List<Vec3> targetQueue}. */
    public final List<Vec3> targetQueue = new ArrayList<>();
    public short mode = MODE_ARTILLERY;

    protected TurretArtilleryEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** {@code TileEntityTurretBaseArtillery.doLOSCheck}. */
    public abstract boolean doLOSCheck();

    /** {@code TileEntityTurretBaseArtillery.enqueueTarget}: only inside the detector range. */
    public void enqueueTarget(double x, double y, double z) {
        if (this.level == null) return;
        Vec3 delta = new Vec3(x, y, z).subtract(this.getTurretPos());
        if (delta.length() <= this.getDecetorRange()) {
            this.targetQueue.add(new Vec3(x, y, z));
        }
    }

    /**
     * Original {@code TileEntityTurretArty.updateEntity} / {@code TileEntityTurretHIMARS.updateEntity}
     * up to the firing tick: the mode branch, the double dead-target check, the search timer and the
     * energy drain are all in the original order.
     */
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
            if (this.tPos != null) this.alignTurret();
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

        if (this.aligned) this.updateFiringTick();

        // Library.chargeTEFromItems(slots, 10, power, maxPower), after the firing pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.syncRenderState();
        this.setChanged();
    }

    /**
     * Original {@code TileEntityTurretBaseArtillery.entityInLOS}: without a line-of-sight check the
     * turret only requires the target to be above the surface height of its own column.
     */
    @Override
    public boolean entityInLOS(Entity e) {
        if (this.doLOSCheck()) return super.entityInLOS(e);

        Vec3 pos = this.getTurretPos();
        Vec3 ent = this.getEntityPos(e);
        double length = ent.subtract(pos).length();
        if (length < this.getDecetorGrace() || length > this.getDecetorRange() * 1.1D) return false;

        Level level = this.level;
        if (level == null) return false;
        int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, Mth.floor(e.getX()),
                Mth.floor(e.getZ()));
        return height < e.getY() + e.getBbHeight();
    }

    /** Clears the manual queue after a shot, the original manual-mode branch of the firing tick. */
    protected void consumeManualTarget() {
        if (this.mode == MODE_MANUAL && !this.targetQueue.isEmpty()) {
            this.targetQueue.remove(0);
            this.tPos = null;
        }
    }

    /** The original {@code handleButtonPacket(value, 5)} mode cycle, usable from the menu. */
    public void cycleMode(short max) {
        this.mode++;
        if (this.mode > max) this.mode = 0;
        this.tPos = null;
        this.targetQueue.clear();
    }

    /** The mode index the menu syncs and the screen shows. */
    @Override public int modeIndex() { return this.mode; }

    /** {@code TileEntityTurretBaseArtillery.sendCommandPosition}: enqueues the block centre at y. */
    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        this.enqueueTarget(x + 0.5D, y, z + 0.5D);
        return true;
    }

    /** {@code TileEntityTurretBaseArtillery.sendCommandEntity}: enqueues the entity position. */
    @Override
    public boolean sendCommandEntity(Entity target) {
        this.enqueueTarget(target.getX(), target.getY(), target.getZ());
        return true;
    }

    @Override public String componentName() { return "ntm_artillery"; }

    @Override
    public void runRORFunction(String name, String[] params) {
        super.runRORFunction(name, params);
        if ("FUN:enqueue".equals(name) && params.length > 2) {
            try {
                int x = Integer.parseInt(params[0]);
                int y = Integer.parseInt(params[1]);
                int z = Integer.parseInt(params[2]);
                this.sendCommandPosition(x, y, z);
                this.setChanged();
            } catch (NumberFormatException ignored) { }
        }
    }

    /** {@code getShellLoaded}-style scan of the nine ammo slots for the first matching item. */
    @Nullable
    protected net.minecraft.world.item.ItemStack firstAmmoOf(java.util.function.Predicate<net.minecraft.world.item.Item> test) {
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            net.minecraft.world.item.ItemStack stack = this.items.get(slot);
            if (!stack.isEmpty() && test.test(stack.getItem())) return stack;
        }
        return null;
    }

    /** Original {@code conusmeAmmo(Item)}: removes one item of that exact type. */
    protected void consumeAmmoItem(net.minecraft.world.item.Item item) {
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            net.minecraft.world.item.ItemStack stack = this.items.get(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                this.removeItem(slot, 1);
                return;
            }
        }
        this.setChanged();
    }

    @Override
    public void updateFiringTick() { }
}
