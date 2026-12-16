package com.hbm.port.overlay;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The {@code hbm:overlay} channel carrying {@link InformMessage} server-to-client, the
 * port of the client-bound {@code PlayerInformPacket} registration. The handler only
 * feeds {@link InformClientState}; it runs on the client thread and never on a server.
 */
public final class InformNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "overlay"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private InformNetwork() { }

    public static boolean isRegistered() {
        return registered;
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(InformMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(InformMessage::encode)
                .decoder(InformMessage::new)
                .consumerMainThread(InformNetwork::handle)
                .add();
    }

    public static void send(ServerPlayer player, InformMessage message) {
        if (player == null || !registered) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    private static void handle(InformMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        InformClientState.push(message.text(), message.id(), message.millis(), System.currentTimeMillis());
        context.setPacketHandled(true);
    }
}
