package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** One channel for the launch pad target box; no other missile packets exist in this stage. */
public final class MissileNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "missile"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private MissileNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(PadTargetMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PadTargetMessage::encode)
                .decoder(PadTargetMessage::new)
                .consumerMainThread(PadTargetMessage::handle)
                .add();
    }

    public static void sendToServer(PadTargetMessage message) {
        CHANNEL.sendToServer(message);
    }
}
