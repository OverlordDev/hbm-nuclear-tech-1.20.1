package com.hbm.port.block.soyuz;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

final class LambdaPadEntity extends PadEntity {
    private static final int INDEX_DOORS = 0;
    private static final int INDEX_ERECTOR = 1;
    private static final int INDEX_ROTOR = 2;
    private static final int INDEX_CLAMPS = 3;
    private static final int INDEX_PISTONS = 4;
    boolean erected, erecting, autolaunch;
    private int delay;

    LambdaPadEntity(BlockPos pos, BlockState state) {
        super(pos, state, 5);
    }

    @Override void update() {
        if (!hasRocketLoaded()) {
            erected = erecting = false;
            countdown = 0;
        }
        if (power < 10_000) return;
        updateStates();
        if (delay > 0) delay--;
        move(delay == 0);
        power -= 10_000;
        if (autolaunch && erected && countdown <= 0) launch();
    }

    private void setTarget(int index, float value, float span, int ticks) {
        target[index] = value;
        speed[index] = span / ticks;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("erecting", erecting);
        tag.putBoolean("erected", erected);
        tag.putBoolean("autolaunch", autolaunch);
        tag.putInt("animationDelay", delay);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        erecting = tag.getBoolean("erecting");
        erected = tag.getBoolean("erected");
        autolaunch = tag.getBoolean("autolaunch");
        delay = tag.getInt("animationDelay");
    }

    public boolean doorsClosed() { return positions[INDEX_DOORS] == 0F; }
    public boolean doorsOpen() { return positions[INDEX_DOORS] == 3F; }
    public boolean erectorDown() { return positions[INDEX_ERECTOR] == 0F; }
    public boolean erectorCenter() { return positions[INDEX_ERECTOR] == 25F; }
    public boolean erectorUp() { return positions[INDEX_ERECTOR] == 27F; }
    public boolean rotorUp() { return positions[INDEX_ROTOR] == 0F; }
    public boolean rotorDown() { return positions[INDEX_ROTOR] == 180F; }
    public boolean clampsOn() { return positions[INDEX_PISTONS] == 0F; }
    public boolean clampsOff() { return positions[INDEX_PISTONS] == 0.75F; }
    public boolean clampsUp() { return positions[INDEX_CLAMPS] == 90F; }
    public boolean clampsDown() { return positions[INDEX_CLAMPS] == 0F; }

    private void updateStates() {
        if(finishedAllMoving() && erecting && !erected) {
            if(erectorDown() && doorsClosed()) {
                setTarget(INDEX_DOORS, 3F, 3F, 60);
                setTarget(INDEX_PISTONS, 0F, 1F, 1);
                setTarget(INDEX_CLAMPS, 0F, 1F, 1);
                setTarget(INDEX_ROTOR, 180F, 180F, 1);
            } else if(erectorDown() && doorsOpen()) {
                delay = 20;
                setTarget(INDEX_ERECTOR, 27F, 27F, 100);
            } else if(erectorUp() && rotorDown()) {
                delay = 20;
                setTarget(INDEX_ROTOR, 0F, 180F, 60);
                setTarget(INDEX_DOORS, 0F, 3F, 60);
            } else if(erectorUp() && rotorUp() && doorsClosed()) {
                delay = 20;
                setTarget(INDEX_ERECTOR, 25F, 2F, 60);
            } else if(erectorCenter() && rotorUp() && doorsClosed()) {
                erected = true;
                setChanged();
            } else {
                erecting = false;
                setChanged();
            }
        }
        if(erected && countdown <= 20 && countdown > 0) {
            erecting = false;
            setChanged();
        }
        if(finishedAllMoving() && !erecting) {
            setTarget(INDEX_DOORS, 0F, 3F, 60);
            if(clampsOn()) {
                setTarget(INDEX_PISTONS, 0.75F, 0.75F, 20);
            } else if(clampsOff() && clampsDown()) {
                delay = 10;
                setTarget(INDEX_CLAMPS, 90F, 90F, 40);
            } else if(clampsUp() && !erectorDown()) {
                delay = 20;
                setTarget(INDEX_ERECTOR, 0F, 25F, 100);
            } else if(erectorDown() && doorsClosed()) {
                if(hasRocketLoaded()) {
                    erecting = true;
                    setChanged();
                }
            }
        }
        if(erected && countdown > 0) {
            countdown--;
            if(countdown <= 0) {
                setChanged();
                sound("entity.soyuztakeoff");
                liftOff();
            }
        }
    }
}
