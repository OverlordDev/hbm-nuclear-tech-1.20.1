package com.hbm.port.explosion;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The {@code hbm:combat} channel carrying the three client packets of the original VNT
 * explosion and the nuclear glyphid blast, with the original wire formats:
 *
 * <ul>
 *   <li>{@code ExplosionKnockbackPacket}: three floats, added to the local player's motion.</li>
 *   <li>{@code ExplosionVanillaNewTechnology...Packet}: float x/y/z/size, int count, then one
 *       signed byte per axis relative to the truncated float origin per block.</li>
 *   <li>{@code AuxParticlePacketNT} with {@code type="muke"}: the NBT's balefire flag and
 *       posX/Y/Z doubles (the port writes them as typed fields instead of NBT).</li>
 * </ul>
 *
 * Handlers run through {@link CombatClientHandler} on the client thread only.
 */
public final class CombatNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "combat"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private static boolean registered;

    private CombatNetwork() { }

    public static boolean isRegistered() {
        return registered;
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(KnockbackMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KnockbackMessage::encode).decoder(KnockbackMessage::new)
                .consumerMainThread(CombatNetwork::handleKnockback).add();
        CHANNEL.messageBuilder(AffectedBlocksMessage.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AffectedBlocksMessage::encode).decoder(AffectedBlocksMessage::decode)
                .consumerMainThread(CombatNetwork::handleAffectedBlocks).add();
        CHANNEL.messageBuilder(AuxMukeMessage.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AuxMukeMessage::encode).decoder(AuxMukeMessage::new)
                .consumerMainThread(CombatNetwork::handleAuxMuke).add();
    }

    public static void sendKnockback(ServerPlayer player, Vec3 motion) {
        if (!registered || player == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new KnockbackMessage((float) motion.x, (float) motion.y, (float) motion.z));
    }

    /** Range 250 around the blast, as in the original {@code TargetPoint(..., 250)} calls. */
    public static void sendAffectedBlocks(Level level, double x, double y, double z, float size,
            Collection<BlockPos> blocks) {
        if (!registered || level.isClientSide) return;
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                x, y, z, 250D, level.dimension())), new AffectedBlocksMessage(x, y, z, size, blocks));
    }

    public static void sendAuxMuke(Level level, double x, double y, double z, boolean balefire) {
        if (!registered || level.isClientSide) return;
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                x, y + 0.5D, z, 250D, level.dimension())), new AuxMukeMessage(x, y + 0.5D, z, balefire));
    }

    private static void handleKnockback(KnockbackMessage message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CombatClientHandler.handleKnockback(message)));
        ctx.setPacketHandled(true);
    }

    private static void handleAffectedBlocks(AffectedBlocksMessage message,
            Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CombatClientHandler.performAffectedBlocks(message)));
        ctx.setPacketHandled(true);
    }

    private static void handleAuxMuke(AuxMukeMessage message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CombatClientHandler.handleAuxMuke(message)));
        ctx.setPacketHandled(true);
    }

    /** {@code ExplosionKnockbackPacket}: three motion floats. */
    public record KnockbackMessage(float x, float y, float z) {
        public KnockbackMessage(FriendlyByteBuf buf) {
            this(buf.readFloat(), buf.readFloat(), buf.readFloat());
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeFloat(x);
            buf.writeFloat(y);
            buf.writeFloat(z);
        }
    }

    /** The compressed affected-block packet, byte for byte as in the original. */
    public record AffectedBlocksMessage(double x, double y, double z, float size, List<BlockPos> blocks) {
        public AffectedBlocksMessage(double x, double y, double z, float size,
                Collection<BlockPos> blocks) {
            this(x, y, z, size, new ArrayList<>(blocks));
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeFloat((float) x);
            buf.writeFloat((float) y);
            buf.writeFloat((float) z);
            buf.writeFloat(size);
            buf.writeInt(blocks.size());
            int ix = (int) x;
            int iy = (int) y;
            int iz = (int) z;
            for (BlockPos pos : blocks) {
                buf.writeByte(pos.getX() - ix);
                buf.writeByte(pos.getY() - iy);
                buf.writeByte(pos.getZ() - iz);
            }
        }

        public static AffectedBlocksMessage decode(FriendlyByteBuf buf) {
            double x = buf.readFloat();
            double y = buf.readFloat();
            double z = buf.readFloat();
            float size = buf.readFloat();
            int count = buf.readInt();
            int ix = (int) x;
            int iy = (int) y;
            int iz = (int) z;
            List<BlockPos> blocks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                blocks.add(new BlockPos(buf.readByte() + ix, buf.readByte() + iy, buf.readByte() + iz));
            }
            return new AffectedBlocksMessage(x, y, z, size, blocks);
        }
    }

    /** {@code AuxParticlePacketNT} muke: balefire flag plus the packet position. */
    public record AuxMukeMessage(double x, double y, double z, boolean balefire) {
        public AuxMukeMessage(FriendlyByteBuf buf) {
            this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean());
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeBoolean(balefire);
        }
    }
}
