package com.hbm.port.energy.wiring;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

record SeparatorConfig(BlockPos pos, long limit, ConnectionPriority priority) {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(HbmPort.MOD_ID, "separator"),
            () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CHANNEL.messageBuilder(SeparatorConfig.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                    buf.writeBlockPos(msg.pos);
                    buf.writeLong(msg.limit);
                    buf.writeEnum(msg.priority);
                })
                .decoder(buf -> new SeparatorConfig(buf.readBlockPos(), buf.readLong(), buf.readEnum(ConnectionPriority.class)))
                .consumerMainThread((msg, ctx) -> msg.apply(ctx.get().getSender())).add();
    }

    void send() { CHANNEL.sendToServer(this); }

    private void apply(ServerPlayer player) {
        if (player == null || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 128) return;
        if (player.level().getBlockEntity(pos) instanceof WiringEntity entity && entity.separator != null) {
            entity.separator.configure(limit, priority);
        }
    }
}
