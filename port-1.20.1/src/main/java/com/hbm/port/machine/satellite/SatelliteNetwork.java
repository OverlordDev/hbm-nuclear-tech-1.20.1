package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * One channel for the satellite/radar slice: the radar map and target-list packets from the server,
 * the map view's "send me the full state" request and the satellite coordinate action.
 */
public final class SatelliteNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "satellite"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private SatelliteNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(RadarStateMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RadarStateMessage::encode)
                .decoder(RadarStateMessage::new)
                .consumerMainThread(RadarStateMessage::handle)
                .add();
        CHANNEL.messageBuilder(SatelliteCoordsMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SatelliteCoordsMessage::encode)
                .decoder(SatelliteCoordsMessage::new)
                .consumerMainThread(SatelliteCoordsMessage::handle)
                .add();
        CHANNEL.messageBuilder(RadarRequestMessage.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RadarRequestMessage::encode)
                .decoder(RadarRequestMessage::new)
                .consumerMainThread(RadarRequestMessage::handle)
                .add();
        CHANNEL.messageBuilder(SatelliteTerminalMessage.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SatelliteTerminalMessage::encode)
                .decoder(SatelliteTerminalMessage::new)
                .consumerMainThread(SatelliteTerminalMessage::handle)
                .add();
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void sendFullMap(ServerPlayer player, BlockPos pos, byte[] map) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), RadarStateMessage.fullMap(pos, map));
    }

    public static void sendMapSlice(ServerPlayer player, BlockPos pos, int index, byte[] map, int offset) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), RadarStateMessage.slice(pos, index, map, offset));
    }

    public static void sendEntries(ServerPlayer player, BlockPos pos, List<RadarEntry> entries) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), RadarStateMessage.entries(pos, entries));
    }

    /** The three payload kinds of {@link RadarStateMessage}. */
    public static final class RadarStateMessage {
        public static final int ACTION_FULL_MAP = 0;
        public static final int ACTION_SLICE = 1;
        public static final int ACTION_ENTRIES = 2;

        private final BlockPos pos;
        private final int action;
        private byte[] map;
        private int index;
        private List<RadarEntry> entries;

        private RadarStateMessage(BlockPos pos, int action, byte[] map, int index, List<RadarEntry> entries) {
            this.pos = pos;
            this.action = action;
            this.map = map;
            this.index = index;
            this.entries = entries;
        }

        public static RadarStateMessage fullMap(BlockPos pos, byte[] map) {
            return new RadarStateMessage(pos, ACTION_FULL_MAP, map, 0, null);
        }

        public static RadarStateMessage slice(BlockPos pos, int index, byte[] map, int offset) {
            byte[] part = new byte[100];
            System.arraycopy(map, offset, part, 0, Math.min(100, Math.max(0, map.length - offset)));
            return new RadarStateMessage(pos, ACTION_SLICE, part, index, null);
        }

        public static RadarStateMessage entries(BlockPos pos, List<RadarEntry> entries) {
            return new RadarStateMessage(pos, ACTION_ENTRIES, null, 0, List.copyOf(entries));
        }

        public RadarStateMessage(FriendlyByteBuf buffer) {
            this.pos = buffer.readBlockPos();
            this.action = buffer.readByte();
            if (this.action == ACTION_FULL_MAP) {
                this.map = buffer.readByteArray();
            } else if (this.action == ACTION_SLICE) {
                this.index = buffer.readShort();
                this.map = buffer.readByteArray(100);
            } else {
                int count = buffer.readShort();
                this.entries = new java.util.ArrayList<>(count);
                for (int i = 0; i < count; i++) this.entries.add(RadarEntry.read(buffer));
            }
        }

        public void encode(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(this.pos);
            buffer.writeByte(this.action);
            if (this.action == ACTION_FULL_MAP) {
                buffer.writeByteArray(this.map);
            } else if (this.action == ACTION_SLICE) {
                buffer.writeShort(this.index);
                buffer.writeByteArray(this.map);
            } else {
                buffer.writeShort(this.entries.size());
                for (RadarEntry entry : this.entries) entry.write(buffer);
            }
        }

        public static void handle(RadarStateMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> SatelliteClientHandler.handleRadarState(message)));
            context.setPacketHandled(true);
        }

        public BlockPos pos() { return this.pos; }
        public int action() { return this.action; }
        public byte[] map() { return this.map; }
        public int index() { return this.index; }
        public List<RadarEntry> entries() { return this.entries; }
    }
}
