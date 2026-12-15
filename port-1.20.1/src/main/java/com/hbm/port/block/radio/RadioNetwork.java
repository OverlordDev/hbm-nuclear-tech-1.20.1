package com.hbm.port.block.radio;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.network.NetworkEvent;

/** The original NBT-based GUI control packet ({@code NBTControlPacket}) shared by the three screens. */
final class RadioNetwork {
    interface EditMenu {
        void applyEdit(CompoundTag tag);
        boolean stillValid(Player player);
    }

    record Edit(int id, CompoundTag tag) {
        Edit(FriendlyByteBuf buf) {
            this(buf.readVarInt(), buf.readNbt());
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(id).writeNbt(tag);
        }

        void apply(Supplier<NetworkEvent.Context> context) {
            Player player = context.get().getSender();
            if (player != null && player.containerMenu instanceof EditMenu menu
                    && menu instanceof AbstractContainerMenu container && container.containerId == id
                    && menu.stillValid(player) && tag != null) {
                menu.applyEdit(tag);
            }
            context.get().setPacketHandled(true);
        }
    }

    private RadioNetwork() { }
}
