package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKKeyPad}: four buttons with the original default colours, one-shot
 * or polling RTTY commands, the seven-tick press animation timer and NBT/control packet keys.
 * The click sound is omitted.
 */
public class RbmkKeyPadEntity extends RbmkPanelEntity {
    public static final int UNIT_COUNT = 4;

    public KeyUnit[] keys = new KeyUnit[UNIT_COUNT];

    public RbmkKeyPadEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_KEYPAD_ENTITY.get(), pos, state, RbmkPanelKind.KEYPAD);
        for (int i = 0; i < UNIT_COUNT; i++) this.keys[i] = new KeyUnit(i);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        for (KeyUnit key : this.keys) key.update(this.level);
    }

    @Override
    public boolean handleButton(Player player, int id) {
        if (id < 0 || id >= UNIT_COUNT) return false;
        this.keys[id].click();
        return true;
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        int active = data.getByte("active");
        int polling = data.getByte("polling");
        for (int i = 0; i < UNIT_COUNT; i++) {
            this.keys[i].active = (active & (1 << i)) != 0;
            this.keys[i].polling = (polling & (1 << i)) != 0;
        }
        for (int i = 0; i < UNIT_COUNT; i++) {
            KeyUnit key = this.keys[i];
            key.color = Mth.clamp(data.getInt("color" + i), 0, 0xFFFFFF);
            key.label = data.getString("label" + i);
            key.rtty = data.getString("rtty" + i);
            key.command = data.getString("cmd" + i);
        }
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.keys[i].writeToNBT(tag, i);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < UNIT_COUNT; i++) this.keys[i].readFromNBT(tag, i);
    }

    public class KeyUnit {
        public boolean polling;
        public boolean isPressed;
        public int color;
        public String label = "";
        public String rtty = "";
        public String command = "";
        public boolean active;
        public int clickTimer;

        public KeyUnit(int initialIndex) {
            if (initialIndex == 0) this.color = 0xFF0000;
            if (initialIndex == 1) this.color = 0xFFFF00;
            if (initialIndex == 2) this.color = 0x0080FF;
            if (initialIndex == 3) this.color = 0x00FF00;
            this.label = "Button " + (initialIndex + 1);
        }

        public void click() {
            if (!this.active) return;
            if (!this.polling) {
                if (this.canSend()) RbmkRtty.broadcast(RbmkKeyPadEntity.this.level, this.rtty, this.command);
                this.isPressed = true;
                this.clickTimer = 7;
            } else {
                this.isPressed = !this.isPressed;
                RbmkKeyPadEntity.this.setChanged();
            }
        }

        public void update(Level level) {
            if (!this.active) return;
            if (this.polling && this.isPressed) {
                if (this.canSend()) RbmkRtty.broadcast(level, this.rtty, this.command);
            }
            if (!this.polling && this.isPressed) {
                if (this.clickTimer-- <= 0) this.isPressed = false;
            }
        }

        public boolean canSend() {
            return this.rtty != null && !this.rtty.isEmpty() && this.command != null && !this.command.isEmpty();
        }

        public void readFromNBT(CompoundTag tag, int index) {
            this.active = tag.getBoolean("active" + index);
            this.polling = tag.getBoolean("polling" + index);
            this.isPressed = tag.getBoolean("isPressed" + index);
            this.color = tag.getInt("color" + index);
            this.label = tag.getString("label" + index);
            this.rtty = tag.getString("rtty" + index);
            this.command = tag.getString("command" + index);
        }

        public void writeToNBT(CompoundTag tag, int index) {
            tag.putBoolean("active" + index, this.active);
            tag.putBoolean("polling" + index, this.polling);
            tag.putBoolean("isPressed" + index, this.isPressed);
            tag.putInt("color" + index, this.color);
            tag.putString("label" + index, this.label);
            tag.putString("rtty" + index, this.rtty);
            tag.putString("command" + index, this.command);
        }
    }
}
