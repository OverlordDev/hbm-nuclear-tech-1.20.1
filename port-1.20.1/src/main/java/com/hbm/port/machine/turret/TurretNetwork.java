package com.hbm.port.machine.turret;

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
 * Turret control and casing channel. Client to server message 0 carries the original
 * {@code NBTControlPacket} fields of {@code TileEntityTurretBaseNT.receiveControl}
 * ({@code name} or {@code del}); server to client message 1 carries the casing aux payload of
 * {@link TurretCasings}.
 */
public final class TurretNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "turret"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private TurretNetwork() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Control.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Control::encode).decoder(Control::new)
                .consumerMainThread(Control::handle).add();
        CHANNEL.messageBuilder(TurretCasings.Spawn.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((spawn, buf) -> encodeSpawn(spawn, buf)).decoder(TurretNetwork::decodeSpawn)
                .consumerMainThread(TurretNetwork::handleSpawn).add();
    }

    public static void sendControl(BlockPos pos, String name, int del) {
        if (!registered) register();
        CHANNEL.sendToServer(new Control(pos, name, del));
    }

    public static void sendCasing(net.minecraft.world.level.Level level, double x, double y,
            double z, TurretCasings.Spawn spawn) {
        if (!registered) register();
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                x, y, z, 50D, level.dimension())), spawn);
    }

    private static void encodeSpawn(TurretCasings.Spawn spawn, FriendlyByteBuf buf) {
        buf.writeByte(spawn.kind());
        buf.writeUtf(spawn.name() == null ? "" : spawn.name(), 128);
        buf.writeDouble(spawn.x());
        buf.writeDouble(spawn.y());
        buf.writeDouble(spawn.z());
        buf.writeFloat(spawn.yaw());
        buf.writeFloat(spawn.pitch());
        buf.writeBoolean(spawn.crouched());
        buf.writeVarInt(spawn.ejectorId());
        buf.writeDouble(spawn.frontMotion());
        buf.writeDouble(spawn.heightMotion());
        buf.writeDouble(spawn.sideMotion());
        buf.writeDouble(spawn.motionVariance());
        buf.writeFloat(spawn.multPitch());
        buf.writeFloat(spawn.multYaw());
        buf.writeBoolean(spawn.smoking());
        buf.writeVarInt(spawn.smokeLife());
        buf.writeDouble(spawn.smokeLift());
        buf.writeVarInt(spawn.nodeLife());
    }

    private static TurretCasings.Spawn decodeSpawn(FriendlyByteBuf buf) {
        return new TurretCasings.Spawn(buf.readByte(), buf.readUtf(128), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(),
                buf.readBoolean(), buf.readVarInt(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(),
                buf.readBoolean(), buf.readVarInt(), buf.readDouble(), buf.readVarInt());
    }

    private static void handleSpawn(TurretCasings.Spawn spawn,
            Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> TurretCasingClient.spawn(spawn)));
        ctx.setPacketHandled(true);
    }

    /** C2S counterpart of {@code NBTControlPacket} for the two whitelist operations. */
    public record Control(BlockPos pos, String name, int del) {
        public Control(FriendlyByteBuf buf) {
            this(buf.readBlockPos(), buf.readUtf(64), buf.readVarInt() - 1);
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.pos);
            buf.writeUtf(this.name == null ? "" : this.name, 64);
            buf.writeVarInt(this.del + 1);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || !player.level().hasChunkAt(this.pos)) return;
                BlockEntity be = player.level().getBlockEntity(this.pos);
                if (!(be instanceof TurretEntity turret) || !turret.hasPermission(player)) return;
                CompoundTag data = new CompoundTag();
                if (this.del >= 0) data.putInt("del", this.del);
                else data.putString("name", this.name == null ? "" : this.name);
                turret.receiveControl(data);
            });
            ctx.setPacketHandled(true);
        }
    }
}
