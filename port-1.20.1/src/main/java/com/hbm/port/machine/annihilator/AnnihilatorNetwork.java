package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The annihilator's one client-to-server message, the pool text field. */
public final class AnnihilatorNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "annihilator"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private AnnihilatorNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(AnnihilatorPoolMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AnnihilatorPoolMessage::encode)
                .decoder(AnnihilatorPoolMessage::new)
                .consumerMainThread(AnnihilatorPoolMessage::handle)
                .add();
    }

    public static void sendToServer(AnnihilatorPoolMessage message) {
        CHANNEL.sendToServer(message);
    }
}
