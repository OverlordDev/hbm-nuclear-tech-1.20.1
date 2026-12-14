package com.hbm.port.machine.annihilator;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Port of {@code com.hbm.packet.toserver.NBTControlPacket} for the annihilator's pool field. */
public record AnnihilatorPoolMessage(BlockPos pos, String pool) {

    public AnnihilatorPoolMessage(FriendlyByteBuf buffer) {
        this(buffer.readBlockPos(), buffer.readUtf(32767));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeUtf(this.pool, 32767);
    }

    public static void handle(AnnihilatorPoolMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (!(player.level().getBlockEntity(message.pos) instanceof AnnihilatorEntity annihilator)) return;
        if (!annihilator.stillValid(player)) return;
        annihilator.receiveControl(message.pool);
    }
}
