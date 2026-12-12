package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Panel state/config channel.
 *
 * <p>The original synced each block entity with {@code networkPackNT} and accepted edits through
 * {@code NBTControlPacket}. This port uses a request packet (refresh or configuration, client to
 * server) and a sync packet (server to client), so the compact GUIs always render
 * server-authoritative state. The server checks distance and block entity identity before
 * applying a configuration.</p>
 */
public final class RbmkPanelNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "rbmk_panels"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private RbmkPanelNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::encode)
                .decoder(Request::decode)
                .consumerMainThread(Request::handle)
                .add();
        CHANNEL.messageBuilder(Sync.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Sync::encode)
                .decoder(Sync::decode)
                .consumerMainThread(Sync::handle)
                .add();
    }

    public static void request(BlockPos pos) {
        CHANNEL.sendToServer(new Request((byte) 0, pos, new CompoundTag()));
    }

    public static void configure(BlockPos pos, CompoundTag tag) {
        CHANNEL.sendToServer(new Request((byte) 1, pos, tag));
    }

    public static void sendSync(ServerPlayer player, BlockPos pos, CompoundTag tag) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Sync(pos, tag));
    }

    public static final class Request {
        private static final byte REQUEST = 0;
        private static final byte CONFIG = 1;

        private final byte action;
        private final BlockPos pos;
        private final CompoundTag tag;

        private Request(byte action, BlockPos pos, CompoundTag tag) {
            this.action = action;
            this.pos = pos;
            this.tag = tag;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeByte(this.action);
            buf.writeBlockPos(this.pos);
            buf.writeNbt(this.tag);
        }

        public static Request decode(FriendlyByteBuf buf) {
            byte action = buf.readByte();
            BlockPos pos = buf.readBlockPos();
            CompoundTag tag = buf.readNbt();
            return new Request(action, pos, tag == null ? new CompoundTag() : tag);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !player.level().isLoaded(this.pos)) return;
                BlockEntity be = player.level().getBlockEntity(this.pos);
                if (!(be instanceof RbmkPanelEntity panel) || !panel.hasPermission(player)) return;
                if (this.action == CONFIG) panel.receiveControl(player, this.tag);
                RbmkPanelNetwork.sendSync(player, this.pos, panel.clientTag());
            });
            context.get().setPacketHandled(true);
        }
    }

    public static final class Sync {
        private final BlockPos pos;
        private final CompoundTag tag;

        private Sync(BlockPos pos, CompoundTag tag) {
            this.pos = pos;
            this.tag = tag;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.pos);
            buf.writeNbt(this.tag);
        }

        public static Sync decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            CompoundTag tag = buf.readNbt();
            return new Sync(pos, tag == null ? new CompoundTag() : tag);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
                if (minecraft.level == null) return;
                BlockEntity be = minecraft.level.getBlockEntity(this.pos);
                if (be instanceof RbmkPanelEntity panel) panel.applyClientTag(this.tag);
            });
            context.get().setPacketHandled(true);
        }
    }
}
