package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.PollutionType;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The {@code hbm:pollution_sync} channel carrying the four cell pollution floats of the local
 * player server-to-client, the pollution slice of the original {@code PermaSyncHandler} packet
 * (pollutant order = {@link PollutionType} order, written as raw floats). The handler only feeds
 * {@link PollutionFog#SYNCED}; it runs on the client thread and never on a server.
 */
public final class PollutionSyncNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "pollution_sync"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private static boolean registered;

    private PollutionSyncNetwork() { }

    public static boolean isRegistered() {
        return registered;
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Message.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Message::encode)
                .decoder(Message::new)
                .consumerMainThread(PollutionSyncNetwork::handle)
                .add();
    }

    public static void send(ServerPlayer player, float[] pollution) {
        if (player == null || !registered) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Message(pollution));
    }

    private static void handle(Message message, Supplier<NetworkEvent.Context> contextSupplier) {
        PollutionFog.setSynced(message.values);
        contextSupplier.get().setPacketHandled(true);
    }

    /** The four floats of one cell, in {@link PollutionType} order. */
    public record Message(float[] values) {
        public Message(FriendlyByteBuf buf) {
            this(readValues(buf));
        }

        private static float[] readValues(FriendlyByteBuf buf) {
            float[] values = new float[PollutionType.values().length];
            for (int i = 0; i < values.length; i++) values[i] = buf.readFloat();
            return values;
        }

        public void encode(FriendlyByteBuf buf) {
            for (float value : values) buf.writeFloat(value);
        }
    }
}
