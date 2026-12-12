package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKGauge}: four gauges with the original default colours, labels,
 * 0..100 range, RTTY channel, polling flag, needle value and NBT keys. The needle smoothing
 * ({@code renderValue}) is kept in the data model although the static block has no TESR.
 */
public class RbmkGaugeEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 4;

    public GaugeUnit[] gauges = new GaugeUnit[UNIT_COUNT];

    public RbmkGaugeEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_GAUGE_ENTITY.get(), pos, state, RbmkPanelKind.GAUGE);
        for (int i = 0; i < UNIT_COUNT; i++) this.gauges[i] = new GaugeUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        for (GaugeUnit gauge : this.gauges) gauge.update(this.level);
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.gauges[i].active = (active & (1 << i)) != 0;
            this.gauges[i].polling = (polling & (1 << i)) != 0;
        }

        for (int i = 0; i < UNIT_COUNT; i++) {
            GaugeUnit gauge = this.gauges[i];
            gauge.color = Mth.clamp(data.getInt("color" + i), 0, 0xFFFFFF);
            gauge.label = data.getString("label" + i);
            gauge.rtty = data.getString("rtty" + i);
            gauge.min = data.getInt("min" + i);
            gauge.max = data.getInt("max" + i);
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.gauges[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.gauges[i].readFromNBT(tag, i);
    }

    public static class GaugeUnit {
        public boolean polling;
        public int color;
        public String label = "";
        public String rtty = "";
        public long min = 0L;
        public long max = 100L;
        public long value;
        public double renderValue;
        public double lastRenderValue;
        public boolean active;

        public GaugeUnit(int initialIndex) {
            if (initialIndex == 0) this.color = 0x800000;
            if (initialIndex == 1) this.color = 0x804000;
            if (initialIndex == 2) this.color = 0x808000;
            if (initialIndex == 3) this.color = 0x000080;
            this.label = "Gauge " + (initialIndex + 1);
        }

        public void updateClient() {
            this.lastRenderValue = this.renderValue;
            double delta = this.value - this.renderValue;
            this.renderValue += delta * 0.1D;
        }

        public void update(net.minecraft.world.level.Level level) {
            if (!this.active) return;
            if (this.rtty == null || this.rtty.isEmpty()) return;

            RbmkRtty.Channel channel = RbmkRtty.listenFresh(level, this.rtty);
            if (channel != null && channel.signal != null) {
                this.value = RbmkRtty.parseInt(channel.signal);
            } else if (this.polling) {
                this.value = 0L;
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
            this.value = tag.getLong("value" + index);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putInt("color" + index, this.color);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putLong("min" + index, this.min);
            tag.putLong("max" + index, this.max);
            tag.putLong("value" + index, this.value);
        }
    }
}
