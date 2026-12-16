package com.hbm.port.block.powergen2;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.material.Components;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class Engine extends BlockEntity implements IEnergyProvider, IFluidStandardTransceiver, IFluidCopiable{
    final Machine kind;
    final HbmFluidTank[] tanks;
    long power;
    int overspeed, cooldown;
    boolean hasCog = true;
    float acceleration, rotor, previousRotor;
    private long lastOutput;
    private boolean lastCog = true;

    Engine(BlockPos pos, BlockState state) {
        super(Powergen2Registration.ENGINE.get(), pos, state);
        kind = ((MachineBlock) state.getBlock()).kind;
        tanks = kind == Machine.STEAM ? new HbmFluidTank[]{new HbmFluidTank(HbmFluids.STEAM, 2000),
                new HbmFluidTank(HbmFluids.SPENTSTEAM, 20)} : new HbmFluidTank[0];
    }

    void tick() {
        float previousSpeed = acceleration;
        if (kind == Machine.STEAM) steam();
        else stirling();
        if (lastCog != hasCog || lastOutput != power || previousSpeed != acceleration) {
            lastCog = hasCog;
            lastOutput = power;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        setChanged();
    }

    void animate() {
        float speed = kind == Machine.STEAM ? acceleration : power * 50F / maxHeat();
        if (kind == Machine.CREATIVE) speed = Math.min(speed, 45);
        previousRotor = rotor;
        rotor += speed;
        if (rotor >= 360) {
            previousRotor -= 360;
            rotor -= 360;
        }
    }

    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(kind == Machine.STEAM ? 5 : 1, 2, kind == Machine.STEAM ? 5 : 1);
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("powerBuffer", power);
        tag.putBoolean("hasCog", hasCog);
        tag.putFloat("acceleration", acceleration);
        tag.putFloat("rotor", rotor);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void handleUpdateTag(CompoundTag tag) {
        power = tag.getLong("powerBuffer");
        hasCog = tag.getBoolean("hasCog");
        acceleration = tag.getFloat("acceleration");
        if (kind == Machine.STEAM) previousRotor = rotor = tag.getFloat("rotor");
    }

    @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    private void steam() {
        tanks[0].setTankType(HbmFluids.STEAM);
        tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        FT_Coolable trait = HbmFluids.STEAM.getTrait(FT_Coolable.class);
        int ops = HeatExchanger.convert(tanks, trait, tanks[0].getMaxFill());
        power = (long) (ops * trait.heatEnergy * (trait.getEfficiency(FT_Coolable.CoolingType.TURBINE) * 0.85));
        acceleration = Mth.clamp(acceleration + (ops > 0 ? 0.1F : -0.1F), 0, 40);
        rotor += acceleration;
        if (rotor >= 360) {
            rotor -= 360;
            HbmSounds.play(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    "block.steamEngineOperate", 1, 0.5F + acceleration / 80);
        }
    }

    int maxHeat() { return kind == Machine.STIRLING ? 300 : 1500; }
    static boolean missing(ItemStack stack) { return stack.hasTag() && stack.getTag().getBoolean("MissingCog"); }

    boolean repair(ItemStack stack) {
        if (hasCog || kind == Machine.CREATIVE || kind == Machine.STEAM || !stack.is(gear().getItem())) return false;
        stack.shrink(1);
        hasCog = true;
        HbmSounds.play(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                "item.upgradePlug", 1.5F, 0.75F);
        setChanged();
        return true;
    }

    private ItemStack gear() { return new ItemStack(kind == Machine.STIRLING ? Components.GEAR_LARGE.get() : Components.GEAR_LARGE_STEEL.get()); }

    private void stirling() {
        if (!hasCog) {
            overspeed = cooldown = 0;
            power = Math.max(0, power - 1);
            return;
        }
        int heat = 0;
        if (level.getBlockEntity(worldPosition.below()) instanceof IHeatSource source) {
            heat = (int) (source.getHeatStored() * 0.1);
            if (heat > 0) source.useUpHeat(heat);
        }
        power = kind == Machine.CREATIVE ? heat : heat / 2;
        if (cooldown > 0) cooldown--;
        if (heat <= maxHeat() || kind == Machine.CREATIVE) {
            overspeed = 0;
            return;
        }
        overspeed++;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1, z = worldPosition.getZ() + 0.5;
        if (overspeed > 60 && cooldown == 0) {
            cooldown = 100;
            HbmSounds.play(level, x, y, z, "block.warnOverspeed", 2, 1);
        }
        if (overspeed > 300) {
            hasCog = false;
            power--;
            level.explode(null, x, y, z, 5, Level.ExplosionInteraction.NONE);
            Direction facing = getBlockState().getValue(MachineBlock.FACING);
            Direction turn = facing.getCounterClockWise();
            com.hbm.port.entity.fx.CogEntity cog = new com.hbm.port.entity.fx.CogEntity(level,
                    x + facing.getStepX(), y, z + facing.getStepZ());
            cog.setOrientation(facing.ordinal());
            cog.setMeta(kind == Machine.STIRLING ? 0 : kind == Machine.CREATIVE ? 2 : 1);
            cog.setDeltaMovement(turn.getStepX(), 1 + (heat - maxHeat()) * 0.0001, turn.getStepZ());
            level.addFreshEntity(cog);
        }
    }

    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public long getPower() { return power; }
    @Override public long getMaxPower() { return power; }
    @Override public void setPower(long value) { power = value; setChanged(); }
    @Override public long getProviderSpeed() { return hasCog ? power : 0; }
    @Override public boolean canConnect(Direction side) { return side != null && (kind != Machine.STEAM || side.getAxis().isHorizontal()); }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return tanks.length == 0 ? tanks : new HbmFluidTank[]{tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return tanks.length == 0 ? tanks : new HbmFluidTank[]{tanks[1]}; }

    /// COPY TOOL ///

    /** Only the steam engine was copiable in the original; the stirling kinds copy nothing. */
    @Override public int[] getFluidIDToCopy() {
        return kind == Machine.STEAM ? IFluidCopiable.super.getFluidIDToCopy() : new int[0];
    }

    @Override public CompoundTag getSettings(Level level, BlockPos pos) {
        return kind == Machine.STEAM ? IFluidCopiable.super.getSettings(level, pos) : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("powerBuffer", power);
        if (kind == Machine.STEAM) {
            tag.putFloat("acceleration", acceleration);
            tanks[0].writeToNBT(tag, "s");
            tanks[1].writeToNBT(tag, "w");
        } else {
            tag.putBoolean("hasCog", hasCog);
            tag.putInt("overspeed", overspeed);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        power = tag.getLong("powerBuffer");
        if (kind == Machine.STEAM) {
            acceleration = tag.getFloat("acceleration");
            tanks[0].readFromNBT(tag, "s");
            tanks[1].readFromNBT(tag, "w");
        } else {
            hasCog = tag.getBoolean("hasCog");
            overspeed = tag.getInt("overspeed");
        }
    }
}
