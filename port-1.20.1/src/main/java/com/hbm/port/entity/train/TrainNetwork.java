package com.hbm.port.entity.train;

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
 * Client-to-server train-inventory key, the port of the original
 * {@code HbmPlayerProps} TRAIN keybind handling: while riding an
 * {@code IGUIProvider} rail car (the cargo tram), open its GUI.
 */
public final class TrainNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "train_inventory"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private TrainNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(OpenMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenMessage::encode)
                .decoder(OpenMessage::new)
                .consumerMainThread(OpenMessage::handle)
                .add();
    }

    public static void sendOpen() {
        CHANNEL.sendToServer(new OpenMessage());
    }

    public record OpenMessage() {
        public OpenMessage(FriendlyByteBuf buffer) { this(); }
        public void encode(FriendlyByteBuf buffer) { }
        public static void handle(OpenMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && player.getVehicle() instanceof TrainCargoTram tram) {
                openTramMenu(player, tram);
            }
            context.setPacketHandled(true);
        }
    }

    public static void openTramMenu(ServerPlayer player, TrainCargoTram tram) {
        if (player.connection == null) return;
        net.minecraftforge.network.NetworkHooks.openScreen(player, tram, buf -> buf.writeVarInt(tram.getId()));
    }
}
