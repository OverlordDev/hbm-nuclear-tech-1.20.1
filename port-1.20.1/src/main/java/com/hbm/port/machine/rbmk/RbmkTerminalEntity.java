package com.hbm.port.machine.rbmk;

import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKTerminal}: 17-line history, channel and repeated-command state,
 * and the original command grammar ({@code chan}, {@code start}, {@code stop}, {@code send},
 * {@code horse}, {@code selfdestruct}, {@code clear}). {@code selfdestruct} runs the original
 * {@code ExplosionVNT(5)} weapon explosion after the block is removed; OpenComputers mode is
 * retained as a flag but has no OC component in this port.
 */
public class RbmkTerminalEntity extends RbmkPanelEntity {
    public String[] history = new String[17];
    public String channel = "";
    public String repeatCmd = "";
    public boolean doesRepeat;
    public boolean ocMode;

    public RbmkTerminalEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_TERMINAL_ENTITY.get(), pos, state, RbmkPanelKind.TERMINAL);
        for (int i = 0; i < this.history.length; i++) this.history[i] = "";
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.ocMode) return;
        if (!this.channel.isEmpty() && !this.repeatCmd.isEmpty()) {
            RbmkRtty.broadcast(this.level, this.channel, this.repeatCmd);
            this.doesRepeat = true;
        } else {
            this.doesRepeat = false;
        }
    }

    public void eval(String cmd) {
        if (cmd == null) return;

        if (this.ocMode) {
            this.push(cmd);
            this.setChanged();
            return;
        }

        this.push(cmd);
        if (cmd.isEmpty()) return;

        if (cmd.startsWith("chan ")) {
            this.channel = cmd.substring(5);
            this.push("Set channel to " + (this.channel.isEmpty() ? "<none>" : this.channel));
            this.setChanged();
            return;
        }

        if (cmd.equals("chan")) {
            this.channel = "";
            this.push("Set channel to <none>");
            this.setChanged();
            return;
        }

        if (cmd.startsWith("start ")) {
            this.repeatCmd = cmd.substring(6);
            this.push("Repeating signal on " + this.channel);
            this.setChanged();
            return;
        }

        if (cmd.equals("stop")) {
            this.repeatCmd = "";
            this.push("Stopping repeat signal");
            this.setChanged();
            return;
        }

        if (cmd.startsWith("send ")) {
            if (this.channel.isEmpty()) {
                this.push("Cannot send - no channel set");
                return;
            }
            RbmkRtty.broadcast(this.level, this.channel, cmd.substring(5));
            this.push("Sent signal on " + this.channel);
            return;
        }

        if (cmd.equals("horse")) {
            this.push("Horse.");
            return;
        }

        if (cmd.equals("selfdestruct")) {
            BlockPos pos = this.worldPosition;
            Level level = this.level;
            level.removeBlock(pos, false);
            ExplosionVNT vnt = new ExplosionVNT(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, 5, null);
            vnt.setEntityProcessor(new EntityProcessorCrossSmooth(1, 50).setupPiercing(5F, 0.5F));
            vnt.setPlayerProcessor(new PlayerProcessorStandard());
            vnt.setSFX(new ExplosionEffectWeapon(10, 2.5F, 1F));
            vnt.explode();
            return;
        }

        if (cmd.equals("clear")) {
            for (int i = 0; i < this.history.length; i++) this.history[i] = "";
            return;
        }

        this.push("Unrecognized command!");
    }

    public void push(String message) {
        for (int i = this.history.length - 2; i > 0; i--) this.history[i] = this.history[i - 1];
        this.history[0] = message;
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        if (data.contains("cmd")) {
            this.eval(data.getString("cmd"));
            this.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("channel", this.channel.isEmpty() ? " " : this.channel);
        tag.putString("repeatCmd", this.repeatCmd.isEmpty() ? " " : this.repeatCmd);
        tag.putBoolean("ocMode", this.ocMode);
        for (int i = 0; i < this.history.length; i++) {
            tag.putString("history" + i, this.history[i] == null || this.history[i].isEmpty() ? " " : this.history[i]);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.channel = tag.getString("channel");
        if (" ".equals(this.channel)) this.channel = "";
        this.repeatCmd = tag.getString("repeatCmd");
        if (" ".equals(this.repeatCmd)) this.repeatCmd = "";
        this.ocMode = tag.getBoolean("ocMode");
        for (int i = 0; i < this.history.length; i++) {
            String line = tag.getString("history" + i);
            this.history[i] = " ".equals(line) ? "" : line;
        }
    }
}
