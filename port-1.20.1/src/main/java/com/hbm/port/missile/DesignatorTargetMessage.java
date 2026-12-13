package com.hbm.port.missile;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/**
 * Target of the manual designator screen, replacing the original client-side GUI write.
 *
 * <p>The server does not trust a slot or an item id from the client: it resolves the manual
 * designator in the player's own hands and writes the {@code xCoord}/{@code zCoord} tags there,
 * then echoes the changed stack back with a container slot packet. The original had no range limit
 * on manual entry, so none is added; the item must be a manual designator or the message is
 * dropped.</p>
 */
public class DesignatorTargetMessage {
    private final int targetX;
    private final int targetZ;

    public DesignatorTargetMessage(int targetX, int targetZ) {
        this.targetX = targetX;
        this.targetZ = targetZ;
    }

    public DesignatorTargetMessage(FriendlyByteBuf buffer) {
        this.targetX = buffer.readInt();
        this.targetZ = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(this.targetX);
        buffer.writeInt(this.targetZ);
    }

    public static void handle(DesignatorTargetMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        ItemStack stack = player.getMainHandItem();
        int slot = player.getInventory().selected;
        if (!(stack.getItem() instanceof DesignatorManualItem)) {
            stack = player.getOffhandItem();
            slot = 40;
        }
        if (!(stack.getItem() instanceof DesignatorManualItem)) return;
        stack.getOrCreateTag().putInt("xCoord", message.targetX);
        stack.getOrCreateTag().putInt("zCoord", message.targetZ);
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, slot, stack));
    }
}
