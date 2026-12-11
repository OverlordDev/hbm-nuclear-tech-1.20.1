package com.hbm.port.machine.anvil;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Port of {@code com.hbm.packet.toserver.AnvilCraftPacket}: recipe index + shift mode. */
public class AnvilCraftMessage {
    private final int recipeIndex;
    private final int mode;

    public AnvilCraftMessage(int recipeIndex, int mode) {
        this.recipeIndex = recipeIndex;
        this.mode = mode;
    }

    public AnvilCraftMessage(FriendlyByteBuf buffer) {
        this.recipeIndex = buffer.readVarInt();
        this.mode = buffer.readVarInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.recipeIndex);
        buffer.writeVarInt(this.mode);
    }

    public static void handle(AnvilCraftMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (!(player.containerMenu instanceof AnvilMenu menu)) return;
        if (!menu.stillValid(player)) return;

        // Recipe index, tier and ingredient checks all happen inside craft(); nothing from
        // the packet is trusted beyond the index/mode pair.
        AnvilCrafting.craft(player, menu.tier, message.recipeIndex, message.mode);
        player.inventoryMenu.broadcastChanges();
    }
}
