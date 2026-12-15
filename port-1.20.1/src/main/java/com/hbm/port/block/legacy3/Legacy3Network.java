package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Packets of the legacy3 slice: tracking-radar state sync and mode button control. */
public final class Legacy3Network {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HbmPort.MOD_ID, "legacy3"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private Legacy3Network() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(RadarSyncMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RadarSyncMessage::encode).decoder(RadarSyncMessage::new)
                .consumerMainThread(RadarSyncMessage::handle).add();
        CHANNEL.messageBuilder(RadarControlMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RadarControlMessage::encode).decoder(RadarControlMessage::new)
                .consumerMainThread(RadarControlMessage::handle).add();
    }

    public static void sendRadarSyncTo(ServerPlayer player, TrackingRadarEntity radar) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), RadarSyncMessage.of(radar));
    }

    /** {@code networkPackNT}: sends the radar state to every player within the original 100 block range. */
    public static void broadcastRadarSync(TrackingRadarEntity radar) {
        if (radar.getLevel() == null || radar.getLevel().isClientSide) return;
        RadarSyncMessage message = RadarSyncMessage.of(radar);
        for (Player player : radar.getLevel().players()) {
            if (player instanceof ServerPlayer serverPlayer
                    && serverPlayer.distanceToSqr(radar.getBlockPos().getCenter()) <= 10_000D) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), message);
            }
        }
    }

    public static void sendControl(BlockPos pos, int mode) {
        CHANNEL.sendToServer(new RadarControlMessage(pos, (byte) mode));
    }

    public static final class RadarSyncMessage {
        final BlockPos pos;
        final long power;
        final int mode;
        final int secondaryTimer;
        final int tertiaryTimer;
        final float progress;
        final boolean wasActive;
        final List<int[]> known;

        RadarSyncMessage(BlockPos pos, long power, int mode, int secondaryTimer, int tertiaryTimer,
                float progress, boolean wasActive, List<int[]> known) {
            this.pos = pos;
            this.power = power;
            this.mode = mode;
            this.secondaryTimer = secondaryTimer;
            this.tertiaryTimer = tertiaryTimer;
            this.progress = progress;
            this.wasActive = wasActive;
            this.known = known;
        }

        static RadarSyncMessage of(TrackingRadarEntity radar) {
            List<int[]> known = new ArrayList<>();
            if (radar.getLevel() != null) {
                SatelliteSavedData data = SatelliteSavedData.get(radar.getLevel());
                for (int[] values : radar.knownSats) {
                    SatelliteBase sat = data.sats.get(values[0]);
                    if (sat == null) continue;
                    known.add(new int[]{sat.getID(), values[1], values[2], values[3]});
                }
            }
            return new RadarSyncMessage(radar.getBlockPos(), radar.power, radar.mode, radar.lastSecondaryTimer,
                    radar.lastTertiaryTimer, (float) radar.progress, radar.wasActive, known);
        }

        RadarSyncMessage(FriendlyByteBuf buf) {
            this.pos = buf.readBlockPos();
            this.power = buf.readLong();
            this.mode = buf.readByte();
            this.secondaryTimer = buf.readByte();
            this.tertiaryTimer = buf.readByte();
            this.progress = buf.readFloat();
            this.wasActive = buf.readBoolean();
            int count = buf.readInt();
            List<int[]> known = new ArrayList<>(Math.max(count, 0));
            for (int i = 0; i < count; i++) {
                known.add(new int[]{buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()});
            }
            this.known = known;
        }

        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.pos);
            buf.writeLong(this.power);
            buf.writeByte(this.mode);
            buf.writeByte(this.secondaryTimer);
            buf.writeByte(this.tertiaryTimer);
            buf.writeFloat(this.progress);
            buf.writeBoolean(this.wasActive);
            buf.writeInt(this.known.size());
            for (int[] values : this.known) {
                for (int value : values) buf.writeInt(value);
            }
        }

        static void handle(RadarSyncMessage message, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> Legacy3ClientHandler.handleRadarSync(message)));
            context.get().setPacketHandled(true);
        }
    }

    public static final class RadarControlMessage {
        final BlockPos pos;
        final byte mode;

        RadarControlMessage(BlockPos pos, byte mode) {
            this.pos = pos;
            this.mode = mode;
        }

        RadarControlMessage(FriendlyByteBuf buf) {
            this.pos = buf.readBlockPos();
            this.mode = buf.readByte();
        }

        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.pos);
            buf.writeByte(this.mode);
        }

        static void handle(RadarControlMessage message, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null) return;
                if (player.level().getBlockEntity(message.pos) instanceof TrackingRadarEntity radar
                        && player.distanceToSqr(message.pos.getCenter()) <= 256D) {
                    radar.control(message.mode);
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
