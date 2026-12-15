package com.hbm.port.block.machines7;

import com.hbm.port.sound.HbmSounds;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

final class SirenSound extends AbstractTickableSoundInstance {
    private record State(Track track, boolean active, int pulse) {}
    private static final WeakHashMap<MachineEntity, State> STATES = new WeakHashMap<>();
    private final MachineEntity source;
    private final State state;

    private SirenSound(MachineEntity m, State s) {
        super(HbmSounds.get(s.track.key), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        source = m;
        state = s;
        looping = s.active;
        attenuation = Attenuation.NONE;
        x = m.getBlockPos().getX();
        y = m.getBlockPos().getY();
        z = m.getBlockPos().getZ();
        tick();
    }
    static void update(MachineEntity m) {
        State state = new State(m.track(), m.active, m.pulse);
        State old = STATES.put(m, state);
        if (state.track != null && !state.equals(old) && (m.active || old != null && old.pulse != m.pulse))
            Minecraft.getInstance().getSoundManager().play(new SirenSound(m, state));
    }
    @Override public void tick() {
        var player = Minecraft.getInstance().player;
        if (source.isRemoved() || player == null || !state.equals(STATES.get(source))) { stop(); return; }
        volume = Math.max(0, 2 - 2 * (float) Math.sqrt(player.distanceToSqr(x, y, z)) / state.track.volume);
    }
}
