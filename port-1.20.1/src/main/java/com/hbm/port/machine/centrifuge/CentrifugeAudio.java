package com.hbm.port.machine.centrifuge;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.sounds.SoundSource;

/** The original looping centrifuge sound with the audioDuration pitch ramp. */
final class CentrifugeAudio extends AbstractSoundInstance implements TickableSoundInstance {
    private final CentrifugeEntity entity;
    private boolean stopped;

    CentrifugeAudio(CentrifugeEntity entity) {
        super(CentrifugeRegistration.CENTRIFUGE_LOOP.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.entity = entity;
        this.looping = true;
        this.volume = 1F;
        this.pitch = 0.5F;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = entity.getBlockPos().getX() + 0.5D;
        this.y = entity.getBlockPos().getY() + 0.5D;
        this.z = entity.getBlockPos().getZ() + 0.5D;
    }

    void update(int audioDuration) { this.pitch = (audioDuration - 10) / 100F + 0.5F; }
    void forceStop() { this.stopped = true; }

    @Override public boolean isStopped() { return stopped; }

    @Override public void tick() {
        if (entity.isRemoved() || !entity.isProgressing || entity.audioDuration <= 10) stopped = true;
    }

    @Override public boolean canPlaySound() { return !stopped && !entity.isRemoved(); }
    @Override public boolean canStartSilent() { return true; }
}
