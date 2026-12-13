package com.hbm.port.machine.satellite;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent by the radar map view when it opens, so the server can answer with the full 40,000 byte map
 * and the current target list. The original GUI received those through its own
 * {@code networkPackNT} packets; a request keeps the first frame complete without relying on
 * packet ordering.
 */
public class RadarRequestMessage {
    private final BlockPos pos;

    public RadarRequestMessage(BlockPos pos) {
        this.pos = pos;
    }

    public RadarRequestMessage(FriendlyByteBuf buffer) {
        this.pos = buffer.readBlockPos();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
    }

    public static void handle(RadarRequestMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        context.enqueueWork(() -> {
            if (!(player.containerMenu instanceof RadarViewMenu menu) || !menu.matches(message.pos)) return;
            BlockPos pos = message.pos;
            if (!player.level().hasChunkAt(pos)) return;
            if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 64D) return;
            if (player.level().getBlockEntity(pos) instanceof RadarEntity radar) radar.sendFullState(player);
        });
        context.setPacketHandled(true);
    }
}
