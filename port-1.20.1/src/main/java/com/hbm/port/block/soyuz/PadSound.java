package com.hbm.port.block.soyuz;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;

final class PadSound extends AbstractTickableSoundInstance {
    private static final WeakHashMap<PadEntity, PadSound[]> ACTIVE = new WeakHashMap<>();
    private final WeakReference<PadEntity> machine;
    private final int index;

    private static SoundEvent event(String name) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("hbm_soyuz", name));
    }

    private PadSound(PadEntity pad, int index, String name, float volume, float pitch) {
        super(event(name), SoundSource.BLOCKS, RandomSource.create());
        machine = new WeakReference<>(pad);
        this.index = index;
        this.volume = volume;
        this.pitch = pitch;
        looping = true;
        position(pad);
    }

    static void update(PadEntity pad) {
        if (pad.layout == Layout.LEGACY) return;
        var sounds = ACTIVE.computeIfAbsent(pad, key -> new PadSound[4]);
        boolean lambda = pad.layout == Layout.LAMBDA;
        for (int i = lambda ? 0 : 1; i < sounds.length; i++) {
            if (!running(pad, i) || sounds[i] != null && !sounds[i].isStopped()) continue;
            sounds[i] = switch (i) {
                case 0 -> new PadSound(pad, i, "door.garage_move", 35, 1);
                case 1 -> new PadSound(pad, i, lambda ? "door.wgh_start" : "door.garage_move", 35, 1);
                case 2 -> new PadSound(pad, i, "door.wgh_big_start", lambda ? 35 : 50, 0.75F);
                default -> new PadSound(pad, i, lambda ? "alarm.regularsiren" : "block.soyuzready", lambda ? 50 : 100, 1);
            };
            Minecraft.getInstance().getSoundManager().play(sounds[i]);
        }
    }

    private static boolean running(PadEntity pad, int index) {
        float[] a = pad.positions;
        if (pad instanceof SoyuzPadEntity soyuz) {
            if (index == 3) return soyuz.soyuzStatus == SoyuzPadEntity.SoyuzStatus.LAUNCHING;
            return pad.power >= 10_000 && a[index+4] > 0 && a[index+4] < 1;
        }
        return switch (index) {
            case 0 -> a[0] > 0 && a[0] < 3;
            case 1 -> !pad.finishedMoving(1) && pad.wasMoving(1);
            case 2 -> a[2] > 0 && a[2] < 180;
            default -> pad.countdown > 0;
        };
    }

    private void position(PadEntity pad) {
        var p = pad.getBlockPos();
        x = p.getX() + 0.5;
        z = p.getZ() + 0.5;
        y = p.getY() + (index == 2 ? 15 : 3);
        if (pad.layout == Layout.SOYUZ) {
            Direction dir = pad.getBlockState().getValue(SoyuzBlock.FACING);
            double distance = index == 3 ? 0 : (index == 1 ? 24 : 18) + 20.5 * (1 - pad.positions[5]);
            x -= dir.getStepX()*4 + dir.getStepZ()*(4 + distance);
            z -= dir.getStepZ()*4 - dir.getStepX()*(4 + distance);
            y = p.getY() + 4;
        }
    }

    @Override public void tick() {
        PadEntity pad = machine.get();
        if (pad == null || pad.isRemoved() || pad.getLevel() != Minecraft.getInstance().level) {
            stop();
            return;
        }
        position(pad);
        if (running(pad, index)) return;
        stop();
        if (index == 3) return;
        boolean lambda = pad.layout == Layout.LAMBDA;
        boolean center = pad.target[1] == 25;
        String name = index == 0 || index == 1 && !lambda ? "door.garage_stop"
                : index == 2 || center ? "door.wgh_big_stop" : "door.wgh_stop";
        float pitch = index == 2 ? 0.75F : index == 1 && lambda && center ? 0.5F : 1;
        pad.getLevel().playLocalSound(x, y, z, event(name), source, lambda && index > 0 ? 25 : 35, pitch, false);
    }
}
