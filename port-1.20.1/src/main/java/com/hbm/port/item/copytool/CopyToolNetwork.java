package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Client-to-server copy-tool key state, the port of the 1.7.10 {@code KeybindPacket} for
 * {@code TOOL_ALT}/{@code TOOL_CTRL}: one message per state change, applied to
 * {@link CopyToolKeys} on the server.
 */
public final class CopyToolNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "copy_tool"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private CopyToolNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(KeyStateMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KeyStateMessage::encode)
                .decoder(KeyStateMessage::new)
                .consumerMainThread(KeyStateMessage::handle)
                .add();
    }

    public static void sendKeyState(boolean alt, boolean ctrl) {
        CHANNEL.sendToServer(new KeyStateMessage(alt, ctrl));
    }

    public record KeyStateMessage(boolean alt, boolean ctrl) {
        public KeyStateMessage(FriendlyByteBuf buffer) {
            this(buffer.readBoolean(), buffer.readBoolean());
        }

        public void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(alt);
            buffer.writeBoolean(ctrl);
        }

        public static void handle(KeyStateMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) CopyToolKeys.set(player, message.alt, message.ctrl);
            context.setPacketHandled(true);
        }
    }
}
