package com.hbm.port.material.armor.powered;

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
 * Client-to-server input for the powered armor jetpack. The server owns {@code enableBackpack}
 * (the C toggle) and the held jump state; nothing the client sends moves the player directly,
 * which keeps the 1.7.10 key semantics without trusting a client position.
 */
public final class PoweredArmorNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "powered_armor"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private PoweredArmorNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(JetpackInputMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JetpackInputMessage::encode)
                .decoder(JetpackInputMessage::new)
                .consumerMainThread(JetpackInputMessage::handle)
                .add();
        CHANNEL.messageBuilder(JetpackToggleMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JetpackToggleMessage::encode)
                .decoder(buffer -> new JetpackToggleMessage())
                .consumerMainThread(JetpackToggleMessage::handle)
                .add();
        CHANNEL.messageBuilder(JetpackStateMessage.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(JetpackStateMessage::encode)
                .decoder(JetpackStateMessage::new)
                .consumerMainThread(JetpackStateMessage::handle)
                .add();
    }

    public static void sendInput(boolean held) {
        CHANNEL.sendToServer(new JetpackInputMessage(held));
    }

    public static void sendToggle() {
        CHANNEL.sendToServer(new JetpackToggleMessage());
    }

    public static void sendState(ServerPlayer player, boolean enabled) {
        CHANNEL.sendTo(new JetpackStateMessage(enabled), player.connection.connection,
                NetworkDirection.PLAY_TO_CLIENT);
    }

    /** {@code HbmPlayerProps.getKeyPressed(EnumKeybind.JETPACK)}, one message per state change. */
    public record JetpackInputMessage(boolean held) {
        public JetpackInputMessage(FriendlyByteBuf buffer) {
            this(buffer.readBoolean());
        }

        public void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(held);
        }

        public static void handle(JetpackInputMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) PoweredArmorHandler.setJetpackInput(player, message.held);
            context.setPacketHandled(true);
        }
    }

    /** {@code HbmPlayerProps} TOGGLE_JETPACK, the original C key. */
    public record JetpackToggleMessage() {
        public void encode(FriendlyByteBuf buffer) { }

        public static void handle(JetpackToggleMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                PoweredArmorHandler.toggleJetpack(player);
                sendState(player, PoweredArmorHandler.isJetpackEnabled(player));
            }
            context.setPacketHandled(true);
        }
    }

    /** Server to client mirror of {@code enableBackpack}, sent on login and after every toggle. */
    public record JetpackStateMessage(boolean enabled) {
        public JetpackStateMessage(FriendlyByteBuf buffer) {
            this(buffer.readBoolean());
        }

        public void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(enabled);
        }

        public static void handle(JetpackStateMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            PoweredArmorHandler.setClientJetpackEnabled(message.enabled);
            contextSupplier.get().setPacketHandled(true);
        }
    }
}
