package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKNumitron}: two seven-digit displays with the original default
 * digit mask {@code 0b01111111}, shorten/leading-zero flags, RTTY channel, polling flag and NBT
 * keys. The segment lights are not rendered (static block model).
 */
public class RbmkNumitronEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 2;

    public DisplayUnit[] displays = new DisplayUnit[UNIT_COUNT];

    public RbmkNumitronEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_NUMITRON_ENTITY.get(), pos, state, RbmkPanelKind.NUMITRON);
        for (int i = 0; i < UNIT_COUNT; i++) this.displays[i] = new DisplayUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        for (DisplayUnit display : this.displays) display.update(this.level);
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        int shorten = data.getByte("shorten_number");
        int leading = data.getByte("leading_zeroes");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.displays[i].active = (active & (1 << i)) != 0;
            this.displays[i].polling = (polling & (1 << i)) != 0;
            this.displays[i].shortenNumber = (shorten & (1 << i)) != 0;
            this.displays[i].leadingZeroes = (leading & (1 << i)) != 0;
        }

        for (int i = 0; i < UNIT_COUNT; i++) {
            this.displays[i].label = data.getString("label" + i);
            this.displays[i].rtty = data.getString("rtty" + i);
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.displays[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.displays[i].readFromNBT(tag, i);
    }

    public static class DisplayUnit {
        public boolean polling;
        public String label = "";
        public String rtty = "";
        public long value;
        public boolean active;
        public boolean leadingZeroes;
        public long activeDigits;
        public boolean shortenNumber;

        public DisplayUnit(int initialIndex) {
            this.label = "Display " + (initialIndex + 1);
            this.activeDigits = 0b01111111;
            this.shortenNumber = true;
            this.leadingZeroes = true;
        }

        public void update(Level level) {
            if (!this.active) return;
            if (this.rtty == null || this.rtty.isEmpty()) return;

            RbmkRtty.Channel channel = RbmkRtty.listenFresh(level, this.rtty);
            if (channel != null && channel.signal != null) {
                this.value = RbmkRtty.parseLong(channel.signal);
            } else if (this.polling) {
                this.value = 0L;
            }
        }

        public void readFromNBT(CompoundTag tag, int index) {
            this.shortenNumber = tag.getBoolean("shorten_number" + index);
            this.activeDigits = tag.getLong("active_digits" + index);
            this.leadingZeroes = tag.getBoolean("leading_zeroes" + index);
            this.active = tag.getBoolean("active" + index);
            this.polling = tag.getBoolean("polling" + index);
            this.label = tag.getString("label" + index);
            this.rtty = tag.getString("rtty" + index);
            this.value = tag.getLong("value" + index);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("shorten_number" + index, this.shortenNumber);
            tag.putLong("active_digits" + index, this.activeDigits);
            tag.putBoolean("leading_zeroes" + index, this.leadingZeroes);
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putLong("value" + index, this.value);
        }
    }
}
