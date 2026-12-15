package com.hbm.port.block.soyuz;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

final class SoyuzPadEntity extends PadEntity {
    private static final int INDEX_STRUT1 = 0;
    private static final int INDEX_STRUT2 = 1;
    private static final int INDEX_STRUT3 = 2;
    private static final int INDEX_STRUT4 = 3;
    private static final int INDEX_STRUT5 = 4;
    private static final int INDEX_CARRIAGE = 5;
    private static final int INDEX_ROTOR = 6;
    private static final int INDEX_TILT = 7;
    enum SoyuzStatus { ABSENT, LOADING, FUELING, READY, LAUNCHING }
    enum ComponentStatus { DEPLOY, RETRACT }
    SoyuzStatus soyuzStatus = SoyuzStatus.ABSENT;
    private ComponentStatus strutStatus = ComponentStatus.RETRACT;
    private ComponentStatus carriageStatus = ComponentStatus.RETRACT;
    private ComponentStatus rotorStatus = ComponentStatus.RETRACT;
    int fuelCountdown;
    static final int FUEL_DURATION = 300;

    SoyuzPadEntity(BlockPos pos, BlockState state) {
        super(pos, state, 8);
    }

    @Override void update() {
        if (!hasRocketLoaded() && finishedAllMoving()) soyuzStatus = SoyuzStatus.ABSENT;
        if (power < 10_000) return;
        updateStates();
        move(true);
        power -= 10_000;
    }

    private void setTarget(int index, boolean deploy, int ticks) {
        target[index] = deploy ? 1F : 0F;
        speed[index] = 1F / ticks;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("fuelCountdown", fuelCountdown);
        tag.putInt("soyuzStatus", soyuzStatus.ordinal());
        tag.putInt("strutStatus", strutStatus.ordinal());
        tag.putInt("carriageStatus", carriageStatus.ordinal());
        tag.putInt("rotorStatus", rotorStatus.ordinal());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (!tag.contains("soyuzStatus")) return;
        fuelCountdown = tag.getInt("fuelCountdown");
        soyuzStatus = SoyuzStatus.values()[tag.getInt("soyuzStatus")];
        strutStatus = ComponentStatus.values()[tag.getInt("strutStatus")];
        carriageStatus = ComponentStatus.values()[tag.getInt("carriageStatus")];
        rotorStatus = ComponentStatus.values()[tag.getInt("rotorStatus")];
    }

    private void updateStates() {
        if(soyuzStatus == SoyuzStatus.ABSENT) {
            if(strutStatus == ComponentStatus.DEPLOY) {
                strutStatus = ComponentStatus.RETRACT;
                for(int i = 0; i <= INDEX_STRUT5; i++) {
                    setTarget(i, false, 60 + level.random.nextInt(21));
                }
            }
            if(carriageStatus == ComponentStatus.DEPLOY) {
                carriageStatus = ComponentStatus.RETRACT;
                setTarget(INDEX_CARRIAGE, false, 100);
            }
            if(carriageStatus == ComponentStatus.RETRACT && finishedMoving(INDEX_CARRIAGE)) {
                if(wasMoving(INDEX_CARRIAGE)) setTarget(INDEX_TILT, true, 3);
                if(target[INDEX_TILT] == 0 && rotorStatus == ComponentStatus.DEPLOY) {
                    rotorStatus = ComponentStatus.RETRACT;
                    setTarget(INDEX_ROTOR, false, 100);
                }
            }
            if(target[INDEX_TILT] > 0 && finishedMoving(INDEX_TILT)) {
                setTarget(INDEX_TILT, false, 3);
            }
            if(hasRocketLoaded() &&
                    carriageStatus == ComponentStatus.RETRACT && finishedMoving(INDEX_CARRIAGE) &&
                    rotorStatus == ComponentStatus.RETRACT && finishedMoving(INDEX_ROTOR)) {
                carriageStatus = ComponentStatus.DEPLOY;
                setTarget(INDEX_CARRIAGE, true, 200);
                soyuzStatus = SoyuzStatus.LOADING;
                return;
            }
        }
        if(soyuzStatus == SoyuzStatus.LOADING) {
            if(rotorStatus == ComponentStatus.RETRACT && finishedMoving(INDEX_CARRIAGE)) {
                rotorStatus = ComponentStatus.DEPLOY;
                setTarget(INDEX_ROTOR, true, 200);
            }
            if(carriageStatus == ComponentStatus.DEPLOY && finishedMoving(INDEX_CARRIAGE) &&
                    rotorStatus == ComponentStatus.DEPLOY && finishedMoving(INDEX_ROTOR)) {
                if(strutStatus == ComponentStatus.RETRACT) {
                    strutStatus = ComponentStatus.DEPLOY;
                    for(int i = 0; i <= INDEX_STRUT5; i++) {
                        setTarget(i, true, 60 + level.random.nextInt(21));
                    }
                } else {
                    boolean strutsDeployed = true;
                    for(int i = 0; i <= INDEX_STRUT5; i++) {
                        if(!finishedMoving(i)) strutsDeployed = false;
                    }
                    if(strutsDeployed) {
                        fuelCountdown = FUEL_DURATION;
                        soyuzStatus = SoyuzStatus.FUELING;
                        return;
                    }
                }
            }
        }
        if(soyuzStatus == SoyuzStatus.FUELING) {
            if(hasAllFuel()) {
                if(fuelCountdown > 0) {
                    fuelCountdown--;
                } else {
                    soyuzStatus = SoyuzStatus.READY;
                    return;
                }
            }
        }
        if(soyuzStatus == SoyuzStatus.READY) {
            if(!hasAllFuel()) {
                fuelCountdown = FUEL_DURATION;
                soyuzStatus = SoyuzStatus.FUELING;
                return;
            }
        }
        if(soyuzStatus == SoyuzStatus.LAUNCHING) {
            if(carriageStatus == ComponentStatus.DEPLOY) {
                carriageStatus = ComponentStatus.RETRACT;
                setTarget(INDEX_CARRIAGE, false, 100);
            }
            if(carriageStatus == ComponentStatus.RETRACT && finishedMoving(INDEX_CARRIAGE)) {
                if(wasMoving(INDEX_CARRIAGE)) setTarget(INDEX_TILT, true, 3);
                if(target[INDEX_TILT] == 0 && rotorStatus == ComponentStatus.DEPLOY) {
                    rotorStatus = ComponentStatus.RETRACT;
                    setTarget(INDEX_ROTOR, false, 100);
                }
            }
            if(target[INDEX_TILT] > 0 && finishedMoving(INDEX_TILT)) {
                setTarget(INDEX_TILT, false, 3);
            }
            if(countdown > 0) {
                countdown--;
                if(countdown % 100 == 0 && countdown > 0) sound("alarm.hatch");
                if(countdown == 20) sound("entity.soyuztakeoff");
            } else {
                if(canLaunch()) {
                    soyuzStatus = SoyuzStatus.ABSENT;
                    liftOff();
                } else {
                    soyuzStatus = SoyuzStatus.READY;
                }
                for(int i = 0; i <= INDEX_STRUT5; i++) {
                    setTarget(i, false, 18 + level.random.nextInt(8));
                }
            }
        }
    }
}
