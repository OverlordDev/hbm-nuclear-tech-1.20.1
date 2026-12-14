package com.hbm.port.machine.satellite;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * The coordinate action of the {@code sat_coord} item, replacing the original
 * {@code NBTItemControlPacket}: x and z are mandatory, y is optional (the original sent it only
 * when the field parsed). The server resolves the held item itself instead of trusting a slot.
 */
public class SatelliteCoordsMessage {
    private final int x;
    private final int y;
    private final int z;
    private final boolean hasY;

    public SatelliteCoordsMessage(int x, int y, int z, boolean hasY) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.hasY = hasY;
    }

    public SatelliteCoordsMessage(FriendlyByteBuf buffer) {
        this.x = buffer.readInt();
        this.y = buffer.readInt();
        this.z = buffer.readInt();
        this.hasY = buffer.readBoolean();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(this.x);
        buffer.writeInt(this.y);
        buffer.writeInt(this.z);
        buffer.writeBoolean(this.hasY);
    }

    public static void handle(SatelliteCoordsMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        context.enqueueWork(() -> {
            net.minecraft.world.item.ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof SatCoordItem)) stack = player.getOffhandItem();
            if (!(stack.getItem() instanceof SatCoordItem)) return;
            SatelliteBase satellite = SatelliteSavedData.get(player.level()).getSatFromFreq(SatChip.frequency(stack));
            if (satellite != null) SatelliteControl.coordinateAction(player.level(), satellite, player,
                    message.x, message.hasY ? message.y : -1, message.z);
        });
        context.setPacketHandled(true);
    }
}
