package com.hbm.port.entity.train.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.train.TrainCargoTram;
import com.hbm.port.entity.train.TrainNetwork;
import com.hbm.port.entity.train.TrainRegistration;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client registration for the train slice, following the port's client patterns:
 * entity renderers (tram/trailer OBJ, empty dummies) via a Dist.CLIENT mod-bus
 * subscriber, menu screens via {@link #registerScreens()} (called on client setup),
 * and the R-key train-inventory binding of the original {@code HbmKeybinds.trainKey}.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TrainClient {
    public static final KeyMapping TRAIN_INV = new KeyMapping("key.hbm.trainInv", GLFW.GLFW_KEY_R, "hbm.key");

    static {
        MinecraftForge.EVENT_BUS.addListener(TrainClient::onClientTick);
    }

    private TrainClient() { }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TRAIN_INV);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TrainRegistration.CARGO_TRAM.get(), RenderTrainCargoTram::new);
        event.registerEntityRenderer(TrainRegistration.CARGO_TRAM_TRAILER.get(), RenderTrainCargoTramTrailer::new);
        event.registerEntityRenderer(TrainRegistration.SEAT_DUMMY.get(), RenderEmpty::new);
        event.registerEntityRenderer(TrainRegistration.BOUNDING_DUMMY.get(), RenderEmpty::new);
    }

    public static void registerScreens() {
        MenuScreens.register(TrainRegistration.CARGO_TRAM_MENU.get(), TrainCargoTramScreen::new);
        MenuScreens.register(TrainRegistration.CARGO_TRAM_TRAILER_MENU.get(), TrainCargoTramTrailerScreen::new);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        while (TRAIN_INV.consumeClick()) {
            if (minecraft.player.getVehicle() instanceof TrainCargoTram) TrainNetwork.sendOpen();
        }
    }
}
