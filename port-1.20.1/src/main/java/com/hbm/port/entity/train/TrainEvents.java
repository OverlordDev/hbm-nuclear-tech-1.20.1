package com.hbm.port.entity.train;

import com.hbm.port.HbmPort;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Port of the original {@code ModEventHandler.worldTick} Phase.END call to
 * {@code EntityRailCarBase.updateMotion(world)} for server worlds.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrainEvents {
    private TrainEvents() { }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        EntityRailCarBase.updateMotion(level);
    }
}
