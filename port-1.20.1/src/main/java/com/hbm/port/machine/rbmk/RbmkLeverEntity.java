package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKLever}: two levers, 0.1-per-tick flip, one-shot or per-tick RTTY
 * commands, original NBT keys and control packet layout. Sounds and the arc-flash particles are
 * omitted with the other presentation effects.
 */
public class RbmkLeverEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 2;

    public LeverUnit[] levers = new LeverUnit[UNIT_COUNT];

    public RbmkLeverEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_LEVER_ENTITY.get(), pos, state, RbmkPanelKind.LEVER);
        for (int i = 0; i < UNIT_COUNT; i++) this.levers[i] = new LeverUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        for (LeverUnit lever : this.levers) lever.update(this.level);
    }

    @Override
    public boolean handleButton(Player player, int id) {
        if (id < 0 || id >= UNIT_COUNT) return false;
        this.levers[id].click();
        return true;
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.levers[i].active = (active & (1 << i)) != 0;
            this.levers[i].polling = (polling & (1 << i)) != 0;
        }
        for (int i = 0; i < UNIT_COUNT; i++) {
            LeverUnit lever = this.levers[i];
            lever.label = data.getString("label" + i);
            lever.rtty = data.getString("rtty" + i);
            lever.commandOn = data.getString("cmdOn" + i);
            lever.commandOff = data.getString("cmdOff" + i);
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.levers[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.levers[i].readFromNBT(tag, i);
    }

    public class LeverUnit {
        public static final float FLIP_SPEED = 1F / 10F;
        public int index;
        public boolean polling;
        public String label = "";
        public String rtty = "";
        public String commandOn = "";
        public String commandOff = "";
        public boolean active;
        public boolean isTurningOn;
        public float flipProgress;
        public float prevFlipProgress;
        public float flipSync;
        public int turnProgress;

        public LeverUnit(int initialIndex) {
            this.index = initialIndex;
            this.label = "Lever " + (initialIndex + 1);
        }

        public void click() {
            if (!this.active) return;
            if (this.flipProgress <= 0F || this.flipProgress >= 1F) {
                // The original lever start sound is part of the omitted presentation layer.
            }
            this.isTurningOn = !this.isTurningOn;
            RbmkLeverEntity.this.setChanged();
        }

        public void update(Level level) {
            this.prevFlipProgress = this.flipProgress;
            if (!this.active) return;

            if (this.polling) {
                if (this.flipProgress >= 1F && this.canSend(this.commandOn)) RbmkRtty.broadcast(level, this.rtty, this.commandOn);
                if (this.flipProgress <= 0F && this.canSend(this.commandOff)) RbmkRtty.broadcast(level, this.rtty, this.commandOff);
            }

            if (this.isTurningOn && this.flipProgress < 1F) {
                this.flipProgress += FLIP_SPEED;
                if (this.flipProgress >= 1F) {
                    this.flipProgress = 1F;
                    if (!this.polling && this.canSend(this.commandOn)) RbmkRtty.broadcast(level, this.rtty, this.commandOn);
                }
            } else if (!this.isTurningOn && this.flipProgress > 0F) {
                this.flipProgress -= FLIP_SPEED;
                if (this.flipProgress <= 0F) {
                    this.flipProgress = 0F;
                    if (!this.polling && this.canSend(this.commandOff)) RbmkRtty.broadcast(level, this.rtty, this.commandOff);
                }
            }
        }

        public void updateClient() {
            this.prevFlipProgress = this.flipProgress;
            if (this.turnProgress > 0) {
                this.flipProgress += (this.flipSync - this.flipProgress) / (float) this.turnProgress;
                --this.turnProgress;
            } else {
                this.flipProgress = this.flipSync;
            }
        }

        public boolean canSend(String command) {
            return this.rtty != null && !this.rtty.isEmpty() && command != null && !command.isEmpty();
        }

        public void readFromNBT(CompoundTag tag, int index) {
            this.active = tag.getBoolean("active" + index);
            this.polling = tag.getBoolean("polling" + index);
            this.isTurningOn = tag.getBoolean("isTurningOn" + index);
            this.flipProgress = tag.getFloat("flipProgress" + index);
            this.label = tag.getString("label" + index);
            this.rtty = tag.getString("rtty" + index);
            this.commandOn = tag.getString("commandOn" + index);
            this.commandOff = tag.getString("commandOff" + index);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putBoolean("isTurningOn" + index, this.isTurningOn);
            tag.putFloat("flipProgress" + index, this.flipProgress);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putString("commandOn" + index, this.commandOn);
            tag.putString("commandOff" + index, this.commandOff);
        }
    }
}
