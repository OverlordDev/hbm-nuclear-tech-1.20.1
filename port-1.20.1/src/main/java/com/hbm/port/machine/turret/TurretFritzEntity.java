package com.hbm.port.machine.turret;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoID;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.Guns7Registration;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityTurretFritz}: "Fritz", the heavy flamethrower turret.
 *
 * <p>Exact values: range 48, grace 2, elevation 45 (depression stays at the 30 degree default), max
 * power 10,000, barrel length 2.25, firing inaccuracy 15, base damage 1 and the default 100 HE/tick
 * consumption. Firing consumes 2 mB of the tank per aligned tick and deals
 * {@code min(heatEnergy / 500_000, 20) * baseDamage}; the projectile is the original
 * {@code XFactoryFlamer.flame_nograv} round, or {@code flame_nograv_bf} when the tank holds
 * balefire. Diesel is {@code FT_Flammable(200_000)} so a full diesel tank deals 0.4 damage per
 * tick.</p>
 *
 * <p>The tank is 16,000 mB of diesel. Slot 9 is the fluid slot of {@code FluidTank.setType(9, 9,
 * slots)} and {@code loadTank(1..8, 9, slots)}, so filled containers in slots 1..8 are drained into
 * it and one {@code ammo_flame_diesel} item converts into 1,000 mB. The tank is saved under the
 * original {@code diesel} prefix.</p>
 */
public class TurretFritzEntity extends TurretEntity implements IFluidCopiable {
    public static final long MAX_POWER = 10_000L;
    public static final double BARREL = 2.25D;
    public static final int TANK_CAPACITY = 16_000;
    /** {@code ammo_standard} FLAME_DIESEL converts into this much diesel. */
    public static final int DIESEL_PER_ITEM = 1_000;
    /** {@code this.tank.getFill() >= 2} and {@code setFill(fill - 2)}. */
    public static final int FILL_PER_SHOT = 2;
    /** The largest heat-energy multiplier of the original. */
    public static final float MAX_HEAT_MULT = 20F;

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.DIESEL, TANK_CAPACITY);

    /** Original default over the own tank; paste stays a no-op (receiver-only original). */
    @Override public int[] getFluidIDToCopy() {
        return tank.getTankType().hasTrait(FT_NoID.class) ? new int[0] : new int[]{tank.getTankType().getId()};
    }

    public TurretFritzEntity(BlockPos pos, BlockState state) {
        this(Turret2Registration.TURRET_FRITZ_ENTITY.get(), pos, state);
    }

    public TurretFritzEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public String turretId() { return "turret_fritz"; }
    /** {@code getAmmoList} returns null: this turret fires its tank, not ammunition items. */
    @Override @Nullable public List<BulletConfig> getAmmoList() { return null; }

    @Override public double getDecetorRange() { return 48D; }
    @Override public double getDecetorGrace() { return 2D; }
    @Override public double getTurretElevation() { return 45D; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public double getBarrelLength() { return BARREL; }
    @Override public double getAcceptableInaccuracy() { return 15D; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_FRITZ_DAMAGE; }

    /** {@code TileEntityTurretFritz.getAccessibleSlotsFromSide}: slots 1..8 only. */
    @Override public int[] getSlotsForFace(net.minecraft.core.Direction side) {
        return new int[]{1, 2, 3, 4, 5, 6, 7, 8};
    }

    /** {@code FT_Flammable.getHeatEnergy() / 500_000F}, capped at 20 and multiplied by the damage. */
    public float fuelDamage(HbmFluid type) {
        if (type == null || !type.hasTrait(FT_Flammable.class)) return 0F;
        FT_Flammable trait = type.getTrait(FT_Flammable.class);
        return Math.min(trait.getHeatEnergy() / 500_000F, MAX_HEAT_MULT) * this.getBaseDamage();
    }

    public boolean canFire() {
        HbmFluid type = this.tank.getTankType();
        return type.hasTrait(FT_Flammable.class) && type.hasTrait(FT_Liquid.class)
                && this.tank.getFill() >= FILL_PER_SHOT;
    }

    /** {@code TileEntityTurretFritz.updateFiringTick}: a flamer round every aligned tick. */
    @Override
    public void updateFiringTick() {
        if (!this.canFire()) return;

        HbmFluid type = this.tank.getTankType();
        this.tank.setFill(this.tank.getFill() - FILL_PER_SHOT);

        Vec3 pos = this.getTurretPos();
        Vec3 vec = new Vec3(this.getBarrelLength(), 0D, 0D)
                .zRot((float) -this.rotationPitch)
                .yRot((float) -(this.rotationYaw + Math.PI * 0.5D));

        BulletConfig config = type == HbmFluids.BALEFIRE
                ? Guns7Registration.FLAME_NOGRAV_BF : Guns7Registration.FLAME_NOGRAV;
        BulletMK4Entity projectile = new BulletMK4Entity(this.level, config, this.fuelDamage(type),
                0.05F, (float) this.rotationYaw, (float) this.rotationPitch);
        projectile.setPos(pos.x + vec.x, pos.y + vec.y, pos.z + vec.z);
        this.level.addFreshEntity(projectile);
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                this.worldPosition.getZ(), "weapon.flamethrowerShoot", 2.0F,
                1.0F + this.level.random.nextFloat() * 0.5F);
        this.setChanged();
    }

    /** {@code updateEntity} fluid half: identifier slot, container drain and diesel ammo items. */
    @Override
    public void tick() {
        super.tick();
        if (this.level == null || this.level.isClientSide) return;

        this.setTankTypeFromSlot();
        for (int slot = 1; slot < 9; slot++) {
            if (FluidContainerSlots.drainInto(this.tank, this.items, slot, 9)) this.setChanged();
        }
        for (int slot = SLOT_AMMO_FIRST; slot <= SLOT_AMMO_LAST; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) continue;
            if (!stack.is(EnumAmmo.FLAME_DIESEL.item())) continue;
            if (this.tank.getTankType() != HbmFluids.DIESEL) continue;
            if (this.tank.getFill() + DIESEL_PER_ITEM > this.tank.getMaxFill()) continue;
            this.tank.setFill(this.tank.getFill() + DIESEL_PER_ITEM);
            this.removeItem(slot, 1);
        }
    }

    /** {@code FluidTank.setType(9, 9, slots)}: the identifier in slot 9 retypes the tank. */
    private void setTankTypeFromSlot() {
        ItemStack stack = this.items.get(9);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() == type) return;
        this.tank.setTankType(type);
        this.setChanged();
    }

    @Override
    protected void loadTurret(CompoundTag tag) { this.tank.readFromNBT(tag, "diesel"); }
    @Override
    protected void saveTurret(CompoundTag tag) { this.tank.writeToNBT(tag, "diesel"); }
}
