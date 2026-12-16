package com.hbm.port.block.wands;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The {@code NBTControlPacket} of the original wand editor screens: a block position plus the
 * editor tag. The server applies it only through the original
 * {@code IControlReceiver.hasPermission} gate (creative, squared distance &lt; 15 * 15) to a
 * wand jigsaw, tandem or structure block entity.
 */
public final class WandControlNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HbmPort.MOD_ID, "wand_control"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private WandControlNetwork() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Message.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Message::encode).decoder(Message::new)
                .consumerMainThread(Message::handle).add();
    }

    public static void sendToServer(BlockPos pos, CompoundTag tag) {
        CHANNEL.sendToServer(new Message(pos, tag));
    }

    /** Original {@code IControlReceiver.hasPermission}: creative and distSq &lt; 15 * 15. */
    public static boolean hasPermission(Level level, Player player, BlockPos pos) {
        if (level == null || level.isClientSide || player == null) return false;
        if (!player.isCreative()) return false;
        double dx = player.getX() - (pos.getX() + 0.5D);
        double dy = player.getY() - (pos.getY() + 0.5D);
        double dz = player.getZ() - (pos.getZ() + 0.5D);
        return dx * dx + dy * dy + dz * dz < 15D * 15D;
    }

    /** Server-side validation shared with the GameTests. Returns false without any effect. */
    public static boolean handleOnServer(@Nullable Level level, @Nullable Player player, @Nullable BlockPos pos,
            @Nullable CompoundTag tag) {
        if (level == null || level.isClientSide || player == null || pos == null || tag == null) return false;
        if (!hasPermission(level, player, pos)) return false;
        if (level.getBlockEntity(pos) instanceof WandJigsawEntity jigsaw) {
            jigsaw.receiveControl(tag);
            return true;
        }
        if (level.getBlockEntity(pos) instanceof WandTandemEntity tandem) {
            tandem.receiveControl(tag);
            return true;
        }
        if (level.getBlockEntity(pos) instanceof WandStructureEntity structure) {
            structure.receiveControl(tag, player);
            return true;
        }
        return false;
    }

    public static final class Message {
        private final BlockPos pos;
        private final CompoundTag tag;

        Message(BlockPos pos, CompoundTag tag) {
            this.pos = pos;
            this.tag = tag;
        }

        Message(FriendlyByteBuf buffer) {
            this.pos = buffer.readBlockPos();
            CompoundTag read = buffer.readNbt();
            this.tag = read == null ? new CompoundTag() : read;
        }

        void encode(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(this.pos);
            buffer.writeNbt(this.tag);
        }

        static void handle(Message message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player == null) return;
            context.enqueueWork(() -> handleOnServer(player.level(), player, message.pos, message.tag));
            context.setPacketHandled(true);
        }

        public BlockPos pos() { return this.pos; }
        public CompoundTag tag() { return this.tag; }
    }
}
