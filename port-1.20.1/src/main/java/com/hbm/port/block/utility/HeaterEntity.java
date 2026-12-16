package com.hbm.port.block.utility;

import com.hbm.port.api.copy.ICopiable;
import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import java.util.HashMap;
import java.util.List;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.sound.LoopAudio;
import com.hbm.port.pollution.PollutionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

abstract class HeaterEntity extends UtilityEntity implements IHeatSource {
    int heat, setting;
    boolean on;

    HeaterEntity(BlockPos pos, BlockState state) { super(pos, state); }
    @Override public int getHeatStored() { return heat; }
    @Override public void useUpHeat(int amount) { heat = Math.max(0, heat - amount); setChanged(); }
    public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("heatEnergy", heat);
        tag.putInt("setting", setting);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        heat = tag.getInt("heatEnergy");
        setting = tag.getInt("setting");
    }

    static final class Electric extends HeaterEntity implements IEnergyReceiver, ICopiable {
        private long power;
        /** Server loop state for the original {@code ELECTRIC_HUM_LOOP} client loop. */
        public final LoopAudio loopAudio = new LoopAudio();
        Electric(BlockPos pos, BlockState state) { super(pos, state); }
        void toggle() { setting = (setting + 1) % 11; setChanged(); }
        long consumption() { return (long) (Math.pow(setting, 1.4D) * 200D); }
        @Override public long getMaxPower() { return consumption() * 20; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long value) { power = value; setChanged(); }
        @Override void tick() {
            int old = heat;
            heat *= 0.999;
            if (level.getBlockEntity(worldPosition.below()) instanceof IHeatSource source) {
                heat += source.getHeatStored() * 0.85;
                source.useUpHeat(source.getHeatStored());
            }
            boolean active = setting > 0 && power >= consumption();
            if (active) {
                power -= consumption();
                heat += setting * 100;
            }
            if (active != on) {
                on = active;
                level.setBlockAndUpdate(worldPosition, getBlockState().setValue(UtilityBlock.RUNNING, on));
            }
            if (active || old != heat) setChanged();
            this.loopAudio.tick(level, worldPosition, active, LoopAudio.ELECTRIC_HUM);
        }
        /** Original {@code TileEntityHeaterElectric} settings: the heat setting only. */
        @Override public CompoundTag getSettings(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("setting", setting);
            return tag;
        }
        @Override public void pasteSettings(CompoundTag nbt, int index, net.minecraft.world.level.Level level,
                net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos) {
            setting = nbt.getInt("setting");
        }
        @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putLong("power", power); }
        @Override public void load(CompoundTag tag) {
            super.load(tag);
            power = tag.getLong("power");
            on = getBlockState().getValue(UtilityBlock.RUNNING);
        }
    }

    static final class Burner extends HeaterEntity implements IFluidStandardTransceiver, IFluidCopiable, IUpgradeInfoProvider {
        /** {@code TileEntityHeaterOilburner.upgradeManager} over slot 3. */
        public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
        final HbmFluidTank tank = new HbmFluidTank(HbmFluids.HEATINGOIL, 16000);
        private final HbmFluidTank[] tanks = {tank};
        private final HbmFluidTank[] smoke = {new HbmFluidTank(HbmFluids.SMOKE, 100),
                new HbmFluidTank(HbmFluids.SMOKE_LEADED, 100), new HbmFluidTank(HbmFluids.SMOKE_POISON, 100)};
        Burner(BlockPos pos, BlockState state) { super(pos, state); setting = 1; }
        @Override public HbmFluidTank[] getAllTanks() { return tanks; }
        @Override public HbmFluidTank[] getReceivingTanks() { return tanks; }
        @Override public HbmFluidTank[] getSendingTanks() { return smoke; }
        private void pollute(int amount) {
            FT_Polluting trait = tank.getTankType().getTrait(FT_Polluting.class);
            if (trait == null) return;
            trait.burnMap.forEach((type, factor) -> {
                HbmFluidTank buffer = smoke[type == PollutionType.SOOT ? 0 : type == PollutionType.HEAVYMETAL ? 1 : 2];
                int total = buffer.getFill() + (int) Math.ceil(factor * amount * 100);
                buffer.setFill(total);
                if (total <= buffer.getMaxFill()) return;
                PollutionHandler.incrementPollution(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        type, (total - buffer.getMaxFill()) / 100F);
                if (level.random.nextInt(3) == 0) level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS, 0.1F, 1.5F);
            });
        }
        /** {@code upgradeManager.getLevel(OVERDRIVE) + 1} (maxBurnRate/maxHeatEnergy scale). */
        int multiplier() {
            this.upgradeManager.checkSlots(this.items, 3, 3);
            return this.upgradeManager.getLevel(MachineUpgradeItem.UpgradeType.OVERDRIVE) + 1;
        }
        @Override public boolean canProvideInfo(MachineUpgradeItem.UpgradeType type, int level, boolean extendedInfo) {
            return type == MachineUpgradeItem.UpgradeType.OVERDRIVE;
        }
        @Override public void provideInfo(MachineUpgradeItem.UpgradeType type, int level, List<String> info, boolean extendedInfo) {
            info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.heater_oilburner"));
            if (type == MachineUpgradeItem.UpgradeType.OVERDRIVE) {
                info.add(IUpgradeInfoProvider.blinkYes());
            }
        }
        @Override public HashMap<MachineUpgradeItem.UpgradeType, Integer> getValidUpgrades() {
            HashMap<MachineUpgradeItem.UpgradeType, Integer> upgrades = new HashMap<>(1);
            upgrades.put(MachineUpgradeItem.UpgradeType.OVERDRIVE, 3);
            return upgrades;
        }
        @Override void tick() {
            boolean changed = FluidContainerSlots.drainInto(tank, items, 0, 1);
            if (getItem(2).getItem() instanceof ItemFluidIdentifier && tank.getTankType() != ItemFluidIdentifier.getPrimary(getItem(2))) {
                tank.setTankType(ItemFluidIdentifier.getPrimary(getItem(2)));
                changed = true;
            }
            int old = heat, max = 500000 * multiplier();
            setting = Math.min(setting, 10 * multiplier());
            heat = Math.min(heat, max);
            if (heat < max) {
                if (on && tank.getTankType().hasTrait(FT_Flammable.class)) {
                    int burn = Math.min(setting, tank.getFill());
                    tank.setFill(tank.getFill() - burn);
                    heat += (int) (tank.getTankType().getTrait(FT_Flammable.class).getHeatEnergy() / 1000) * burn;
                    if (burn > 0 && level.getGameTime() % 5 == 0) {
                        pollute(burn * 5);
                    }
                    changed |= burn > 0;
                } else heat = Math.max(0, heat - Math.max(1, heat / 1000));
            }
            if (changed || heat != old) setChanged();
        }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tank.writeToNBT(tag, "tank");
            for (int i = 0; i < smoke.length; i++) smoke[i].writeToNBT(tag, "smoke" + i);
            tag.putBoolean("isOn", on);
        }
        @Override public void load(CompoundTag tag) {
            super.load(tag);
            tank.readFromNBT(tag, "tank");
            for (int i = 0; i < smoke.length; i++) smoke[i].readFromNBT(tag, "smoke" + i);
            on = tag.getBoolean("isOn");
        }
        /** Original {@code getSettings}: fuel id, running flag and burn rate. */
        @Override public CompoundTag getSettings(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("fluidID", new int[]{tank.getTankType().getId()});
            tag.putBoolean("isOn", on);
            tag.putInt("burnRate", setting);
            return tag;
        }
        /** Original {@code pasteSettings}: burn rate clamped to {@code 10 * (overdrive + 1)}. */
        @Override public void pasteSettings(CompoundTag nbt, int index, net.minecraft.world.level.Level level,
                net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos) {
            int[] ids = nbt.getIntArray("fluidID");
            if (index < 0 || index >= ids.length) return;
            tank.setTankType(HbmFluids.fromId(ids[index]));
            if (nbt.contains("isOn")) on = nbt.getBoolean("isOn");
            if (nbt.contains("burnRate")) setting = Math.min(nbt.getInt("burnRate"), 10 * multiplier());
        }
    }
}
