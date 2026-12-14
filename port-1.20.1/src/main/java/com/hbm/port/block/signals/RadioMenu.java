package com.hbm.port.block.signals;

import com.hbm.port.block.signals.SignalsRegistration.Kind;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public final class RadioMenu extends AbstractContainerMenu {
    final RadioEntity radio;

    RadioMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (RadioEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
        radio.load(buf.readNbt());
    }

    RadioMenu(int id, Inventory inv, RadioEntity radio) {
        super(SignalsRegistration.MENU.get(), id);
        this.radio = radio;
        if (radio.kind != Kind.COUNTER) return;
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(radio.filters, i, 138, 18 + 44 * i) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack item) { return false; }
            });
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 12 + 18 * (i % 9), 156 + 18 * (i / 9)));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 12 + 18 * i, 214));
    }

    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (radio.kind == Kind.COUNTER && slot >= 0 && slot < 3) {
            radio.filter(slot, getCarried(), button == 1 && type == ClickType.PICKUP);
        } else super.clicked(slot, button, type, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) {
        double distance = player.distanceToSqr(radio.getBlockPos().getCenter());
        return player.level().getBlockEntity(radio.getBlockPos()) == radio && (radio.kind == Kind.COUNTER ? distance <= 144 : distance < 256);
    }

    record Edit(int id, CompoundTag changes) {
        Edit(FriendlyByteBuf buf) { this(buf.readVarInt(), buf.readNbt()); }
        void write(FriendlyByteBuf buf) { buf.writeVarInt(id).writeNbt(changes); }
        void apply(Supplier<NetworkEvent.Context> context) {
            Player player = context.get().getSender();
            if (player != null && player.containerMenu instanceof RadioMenu menu && menu.containerId == id
                    && menu.stillValid(player) && changes != null) menu.radio.configure(changes);
            context.get().setPacketHandled(true);
        }
    }
}
