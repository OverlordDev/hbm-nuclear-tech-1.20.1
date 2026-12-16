package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Client-to-server channel update for the RTTY pager/designator, the port of the original
 * {@code NBTItemControlPacket} {@code {"chan": ...}} payload for these two items. The server
 * applies it to the player's main-hand stack, matching the original handler's
 * {@code player.getHeldItem()} and {@code IItemControlReceiver} check.
 */
public final class ArmorFoodNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "armor_food"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private ArmorFoodNetwork() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(ChannelMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChannelMessage::encode)
                .decoder(ChannelMessage::new)
                .consumerMainThread(ChannelMessage::handle)
                .add();
    }

    public static void sendChannel(String channel) {
        CHANNEL.sendToServer(new ChannelMessage(channel == null ? "" : channel));
    }

    /** Server-side body of the original control packet. */
    public static boolean applyToHeld(Player player, String channel) {
        if (player == null) return false;
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.getItem() instanceof RttyPagerItem || held.getItem() instanceof RttyDesignatorItem) {
            held.getOrCreateTag().putString(RttyDesignatorItem.KEY_CHANNEL, channel == null ? "" : channel);
            return true;
        }
        return false;
    }

    public record ChannelMessage(String channel) {
        public ChannelMessage(FriendlyByteBuf buffer) {
            this(buffer.readUtf());
        }

        public void encode(FriendlyByteBuf buffer) {
            buffer.writeUtf(channel == null ? "" : channel);
        }

        public static void handle(ChannelMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) applyToHeld(player, message.channel);
            context.setPacketHandled(true);
        }
    }
}
