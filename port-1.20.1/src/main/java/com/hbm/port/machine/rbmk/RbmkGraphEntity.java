package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKGraph}: two graph units with the original 30-value ring
 * (2 samples/second for 15 seconds), polling flag, label, RTTY channel, fixed min/max bounds,
 * NBT keys and control packet layout. The 3D graph panel is replaced by a static block; the
 * unit data model is unchanged.
 */
public class RbmkGraphEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 2;
    public static final int VALUE_COUNT = 30;

    public GraphUnit[] graphs = new GraphUnit[UNIT_COUNT];

    public RbmkGraphEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_GRAPH_ENTITY.get(), pos, state, RbmkPanelKind.GRAPH);
        for (int i = 0; i < UNIT_COUNT; i++) this.graphs[i] = new GraphUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 10 == 0) this.updateGraphs();
    }

    /** One sample for both graphs; called by the ten-tick gate and by the game tests. */
    public void updateGraphs() {
        if (this.level == null || this.level.isClientSide) return;
        for (GraphUnit graph : this.graphs) graph.update(this.level);
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.graphs[i].active = (active & (1 << i)) != 0;
            this.graphs[i].polling = (polling & (1 << i)) != 0;
        }

        for (int i = 0; i < UNIT_COUNT; i++) {
            GraphUnit graph = this.graphs[i];
            graph.label = data.getString("label" + i);
            graph.rtty = data.getString("rtty" + i);
            if (data.contains("min" + i)) {
                graph.min = data.getLong("min" + i);
                graph.minBound = true;
            } else {
                graph.minBound = false;
            }
            if (data.contains("max" + i)) {
                graph.max = data.getLong("max" + i);
                graph.maxBound = true;
            } else {
                graph.maxBound = false;
            }
            if (graph.max < graph.min) {
                long temp = graph.max;
                graph.max = graph.min;
                graph.min = temp;
            }
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.graphs[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.graphs[i].readFromNBT(tag, i);
    }

    public static class GraphUnit {
        public boolean polling;
        public String label = "";
        public String rtty = "";
        public long[] values = new long[VALUE_COUNT];
        public boolean active;
        public long min;
        public boolean minBound;
        public long max;
        public boolean maxBound;

        public GraphUnit(int initialIndex) {
            this.label = "Graph " + (initialIndex + 1);
        }

        public void update(Level level) {
            if (!this.active) return;
            if (this.rtty == null || this.rtty.isEmpty()) return;

            long signal = 0L;
            RbmkRtty.Channel channel = RbmkRtty.listenFresh(level, this.rtty);
            if (channel != null && channel.signal != null) {
                signal = RbmkRtty.parseLong(channel.signal);
                this.pushValue(signal);
            } else if (this.polling) {
                this.pushValue(0L);
            }
        }

        public void pushValue(long value) {
            for (int i = 1; i < this.values.length; i++) this.values[i - 1] = this.values[i];
            this.values[this.values.length - 1] = value;
        }

        public void readFromNBT(CompoundTag tag, int index) {
            this.active = tag.getBoolean("active" + index);
            this.polling = tag.getBoolean("polling" + index);
            this.label = tag.getString("label" + index);
            this.rtty = tag.getString("rtty" + index);
            this.minBound = tag.getBoolean("minBound" + index);
            this.min = tag.getLong("min" + index);
            this.maxBound = tag.getBoolean("maxBound" + index);
            this.max = tag.getLong("max" + index);
            for (int i = 0; i < this.values.length; i++) this.values[i] = tag.getLong("value" + index + "_" + i);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putBoolean("minBound" + index, this.minBound);
            tag.putLong("min" + index, this.min);
            tag.putBoolean("maxBound" + index, this.maxBound);
            tag.putLong("max" + index, this.max);
            for (int i = 0; i < this.values.length; i++) tag.putLong("value" + index + "_" + i, this.values[i]);
        }
    }
}
