package com.hbm.port.missile;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * The rusted pad's "release missile" click, replacing the original
 * {@code NBTControlPacket} with a {@code release} flag that the server applied through
 * {@code IControlReceiver.receiveControl}.
 *
 * <p>The message carries no data: the server uses the menu the player currently has open, so a
 * client cannot release a pad it is not standing at. The original cleared {@code missileLoaded}
 * and put one {@code missile_doomsday_rusted} into the output slot when that slot was empty; the
 * port clears the flag, because the damaged tier 4 payload item is not registered (see
 * {@code merge/missile3/NOTES.md}).</p>
 */
public class PadReleaseMessage {
    public PadReleaseMessage() { }

    public PadReleaseMessage(FriendlyByteBuf buffer) { }

    public void encode(FriendlyByteBuf buffer) { }

    public static void handle(PadReleaseMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (!(player.containerMenu instanceof LaunchPadRustedMenu menu)) return;
        if (!menu.stillValid(player)) return;
        if (!(menu.padContainer() instanceof LaunchPadRustedEntity pad)) return;
        if (player.distanceToSqr(pad.getBlockPos().getX() + 0.5D, pad.getBlockPos().getY() + 0.5D,
                pad.getBlockPos().getZ() + 0.5D) > 64D) return;
        pad.release();
    }
}
