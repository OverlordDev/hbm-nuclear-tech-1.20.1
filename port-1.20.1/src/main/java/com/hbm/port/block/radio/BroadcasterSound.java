package com.hbm.port.block.radio;

import com.hbm.port.sound.HbmSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Client loop of {@code MainRegistry.proxy.getLoopedSound("hbm:block.broadcastN", ..., 25, 25, 1, 20)}. */
final class BroadcasterSound extends AbstractTickableSoundInstance {
    private static final Map<BlockPos, BroadcasterSound> ACTIVE = new HashMap<>();
    private final BlockPos pos;
    private int age;

    private BroadcasterSound(BlockPos pos) {
        super(HbmSounds.get("block.broadcast" + (new Random(pos.getX() + pos.getY() + pos.getZ()).nextInt(3) + 1)),
                SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.pos = pos.immutable();
        looping = true;
        attenuation = Attenuation.NONE;
        x = pos.getX();
        y = pos.getY();
        z = pos.getZ();
        pitch = 1.0F;
    }

    static void tick(Level level, BlockPos pos) {
        BroadcasterSound sound = ACTIVE.get(pos);
        if (sound == null) {
            sound = new BroadcasterSound(pos);
            ACTIVE.put(sound.pos, sound);
            Minecraft.getInstance().getSoundManager().play(sound);
        }
        sound.age = 0;
    }

    @Override public void tick() {
        age++;
        if (age > 40) {
            stop();
            ACTIVE.remove(pos, this);
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player == null) {
            volume = 0;
            return;
        }
        double dist = Math.sqrt(player.distanceToSqr(x, y, z));
        volume = (float) Math.max(0, dist / 25D * -25D + 25D);
    }
}
