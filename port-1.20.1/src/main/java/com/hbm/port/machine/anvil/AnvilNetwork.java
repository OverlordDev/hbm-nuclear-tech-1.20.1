package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AnvilNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "anvil"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private AnvilNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(AnvilCraftMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AnvilCraftMessage::encode)
                .decoder(AnvilCraftMessage::new)
                .consumerMainThread(AnvilCraftMessage::handle)
                .add();
    }

    public static void sendToServer(AnvilCraftMessage message) {
        CHANNEL.sendToServer(message);
    }
}
