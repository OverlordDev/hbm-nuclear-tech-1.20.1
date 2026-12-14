package com.hbm.port.block.pneumatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class TerminalSync {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("hbm", "pneumatic"),
            () -> "1", "1"::equals, "1"::equals);
    record Entry(int index, ItemStack stack, long amount) { }
    record Click(int menu, int index, int action) { }
    record Batch(int menu, List<Entry> entries) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(menu);
            buf.writeCollection(entries, (b, e) -> {
                b.writeVarInt(e.index);
                b.writeItem(e.stack);
                b.writeLong(e.amount);
            });
        }
        static Batch decode(FriendlyByteBuf buf) {
            return new Batch(buf.readVarInt(), buf.readList(b -> new Entry(b.readVarInt(), b.readItem(), b.readLong())));
        }
    }

    static void register() {
        CHANNEL.messageBuilder(Batch.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder(Batch::encode).decoder(Batch::decode)
                .consumerMainThread((msg, context) -> Client.apply(msg)).add();
        CHANNEL.messageBuilder(Click.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder((msg, buf) -> {
            buf.writeVarInt(msg.menu);
            buf.writeVarInt(msg.index);
            buf.writeByte(msg.action);
        }).decoder(b -> new Click(b.readVarInt(), b.readVarInt(), b.readByte())).consumerMainThread((msg, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu instanceof PneumaticMenu menu && menu.containerId == msg.menu && menu.stillValid(player)) {
                menu.terminalClick(msg.index, msg.action);
            }
        }).add();
    }
    private static class Client {
        static void apply(Batch msg) {
            var player = Minecraft.getInstance().player;
            if (player != null && player.containerMenu instanceof PneumaticMenu menu && menu.containerId == msg.menu) {
                for (Entry e : msg.entries) menu.entries.put(e.index, e);
                menu.revision++;
            }
        }
    }
    static void click(int menu, int index, int action) { CHANNEL.sendToServer(new Click(menu, index, action)); }

    static void update(PneumaticMenu menu, ServerPlayer player, Map<PneumaticNetwork.Key, Long> listing) {
        List<Entry> changes = new ArrayList<>();
        for (var key : listing.keySet()) menu.ids.computeIfAbsent(key, k -> menu.ids.size());
        for (var pair : menu.ids.entrySet()) {
            int id = pair.getValue();
            long count = listing.getOrDefault(pair.getKey(), 0L);
            Entry previous = menu.entries.get(id);
            if (previous != null && previous.amount == count) continue;
            Entry entry = new Entry(id, pair.getKey().stack(), count);
            menu.entries.put(id, entry);
            changes.add(entry);
        }
        for (int i = 0; i < changes.size(); i += 48) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Batch(menu.containerId, changes.subList(i, Math.min(i + 48, changes.size()))));
        }
    }
}
