package com.hbm.port.machine.centrifuge;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class CentrifugeClient {
    private static final Map<BlockPos, CentrifugeAudio> AUDIO = new HashMap<>();

    private CentrifugeClient() { }

    static void registerScreen() {
        MenuScreens.register(CentrifugeRegistration.CENTRIFUGE_MENU.get(), CentrifugeScreen::new);
    }

    /** Original client branch: +2 per tick spinning up, -3 per tick spinning down, clamped 0..60. */
    static void tickAudio(CentrifugeEntity centrifuge) {
        if (centrifuge.isProgressing) centrifuge.audioDuration += 2;
        else centrifuge.audioDuration -= 3;
        centrifuge.audioDuration = Mth.clamp(centrifuge.audioDuration, 0, 60);

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        BlockPos pos = centrifuge.getBlockPos();
        CentrifugeAudio audio = AUDIO.get(pos);
        boolean audible = centrifuge.audioDuration > 10 && player != null
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) < 25D * 25D;

        if (audible) {
            if (audio == null || audio.isStopped()) {
                audio = new CentrifugeAudio(centrifuge);
                AUDIO.put(pos, audio);
                minecraft.getSoundManager().play(audio);
            }
            audio.update(centrifuge.audioDuration);
        } else if (audio != null) {
            audio.forceStop();
            AUDIO.remove(pos);
        }
    }

    static void stopAudio(BlockPos pos) {
        CentrifugeAudio audio = AUDIO.remove(pos);
        if (audio != null) audio.forceStop();
    }
}
