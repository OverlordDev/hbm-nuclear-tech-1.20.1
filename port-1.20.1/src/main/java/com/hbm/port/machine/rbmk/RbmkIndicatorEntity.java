package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKIndicator}: six lamps with the original alternating red/yellow
 * defaults, 0..100 bounds, inverse operation when max is below min, polling flag and NBT keys.
 */
public class RbmkIndicatorEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 6;

    public IndicatorUnit[] indicators = new IndicatorUnit[UNIT_COUNT];

    public RbmkIndicatorEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_INDICATOR_ENTITY.get(), pos, state, RbmkPanelKind.INDICATOR);
        for (int i = 0; i < UNIT_COUNT; i++) this.indicators[i] = new IndicatorUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        for (IndicatorUnit indicator : this.indicators) indicator.update(this.level);
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.indicators[i].active = (active & (1 << i)) != 0;
            this.indicators[i].polling = (polling & (1 << i)) != 0;
        }

        for (int i = 0; i < UNIT_COUNT; i++) {
            IndicatorUnit indicator = this.indicators[i];
            indicator.color = Mth.clamp(data.getInt("color" + i), 0, 0xFFFFFF);
            indicator.label = data.getString("label" + i);
            indicator.rtty = data.getString("rtty" + i);
            indicator.min = data.contains("min" + i) ? data.getInt("min" + i) : Integer.MIN_VALUE;
            indicator.max = data.contains("max" + i) ? data.getInt("max" + i) : Integer.MAX_VALUE;
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.indicators[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.indicators[i].readFromNBT(tag, i);
    }

    public static class IndicatorUnit {
        public boolean polling;
        public int color;
        public String label = "";
        public String rtty = "";
        public long min = 0L;
        public long max = 100L;
        public boolean light;
        public boolean active;

        public IndicatorUnit(int initialIndex) {
            this.color = initialIndex % 2 == 0 ? 0xFF0000 : 0xFFFF00;
            this.label = "Indicator " + (initialIndex + 1);
        }

        public void update(Level level) {
            if (!this.active) return;
            if (this.rtty == null || this.rtty.isEmpty()) return;

            RbmkRtty.Channel channel = RbmkRtty.listenFresh(level, this.rtty);
            if (channel != null && channel.signal != null) {
                this.decideLight(RbmkRtty.parseInt(channel.signal));
            } else if (this.polling) {
                this.decideLight(0L);
            }
        }

        private void decideLight(long value) {
            if (this.min <= this.max) {
                this.light = value >= this.min && value <= this.max;
            } else {
                this.light = value < this.max || value > this.min;
            }
        }

        public void readFromNBT(CompoundTag tag, int index) {
            this.active = tag.getBoolean("active" + index);
            this.polling = tag.getBoolean("polling" + index);
            this.color = tag.getInt("color" + index);
            this.label = tag.getString("label" + index);
            this.rtty = tag.getString("rtty" + index);
            this.min = tag.getLong("min" + index);
            this.max = tag.getLong("max" + index);
            this.light = tag.getBoolean("light" + index);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putInt("color" + index, this.color);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putLong("min" + index, this.min);
            tag.putLong("max" + index, this.max);
            tag.putBoolean("light" + index, this.light);
        }
    }
}
