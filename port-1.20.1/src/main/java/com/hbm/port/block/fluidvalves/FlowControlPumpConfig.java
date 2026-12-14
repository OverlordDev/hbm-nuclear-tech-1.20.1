package com.hbm.port.block.fluidvalves;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Port of the {@code NBTControlPacket} that {@code GUIPump.onGuiClosed} sends: pressure and
 * priority are always present, capacity only when the text field parsed as an integer. The same
 * 128-squared permission radius as {@code TileEntityFlowControlPump.hasPermission} is enforced.
 */
record FlowControlPumpConfig(BlockPos pos, boolean hasCapacity, int capacity, int pressure, int priority) {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HbmPort.MOD_ID, "fluid_valves"),
            () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CHANNEL.messageBuilder(FlowControlPumpConfig.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                    buf.writeBlockPos(msg.pos);
                    buf.writeBoolean(msg.hasCapacity);
                    buf.writeInt(msg.capacity);
                    buf.writeInt(msg.pressure);
                    buf.writeInt(msg.priority);
                })
                .decoder(buf -> new FlowControlPumpConfig(buf.readBlockPos(), buf.readBoolean(), buf.readInt(),
                        buf.readInt(), buf.readInt()))
                .consumerMainThread((msg, ctx) -> msg.apply(ctx.get().getSender())).add();
    }

    void send() {
        CHANNEL.sendToServer(this);
    }

    private void apply(ServerPlayer player) {
        if (player == null || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 128D) return;
        if (player.level().getBlockEntity(pos) instanceof FlowControlPumpEntity pump) {
            CompoundTag data = new CompoundTag();
            if (hasCapacity) data.putInt("capacity", capacity);
            data.putByte("pressure", (byte) pressure);
            data.putByte("priority", (byte) priority);
            pump.receiveControl(data);
            player.level().sendBlockUpdated(pos, pump.getBlockState(), pump.getBlockState(), 2);
        }
    }
}
