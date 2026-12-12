package com.hbm.port.missile;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Target-coordinate update of the launch pad GUI, replacing the original designator item. */
public class PadTargetMessage {
    private final int targetX;
    private final int targetZ;

    public PadTargetMessage(int targetX, int targetZ) {
        this.targetX = targetX;
        this.targetZ = targetZ;
    }

    public PadTargetMessage(FriendlyByteBuf buffer) {
        this.targetX = buffer.readInt();
        this.targetZ = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(this.targetX);
        buffer.writeInt(this.targetZ);
    }

    public static void handle(PadTargetMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (!(player.containerMenu instanceof LaunchPadMenu menu)) return;
        if (!menu.stillValid(player)) return;
        if (!(menu.padContainer() instanceof LaunchPadEntity pad)) return;
        /* Do not trust coordinates from a GUI that is not the pad's own menu. */
        if (player.distanceToSqr(pad.getBlockPos().getX() + 0.5D, pad.getBlockPos().getY() + 0.5D,
                pad.getBlockPos().getZ() + 0.5D) > 64D) return;
        pad.setTarget(message.targetX, message.targetZ);
    }
}
