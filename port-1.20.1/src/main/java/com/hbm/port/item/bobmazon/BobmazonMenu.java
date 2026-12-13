package com.hbm.port.item.bobmazon;

import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of the purchase handler {@code ItemBobmazonPacket.Handler} and the page state of
 * {@code GUIScreenBobmazon}.
 *
 * <p>The 1.7.10 catalog was a plain {@code GuiScreen} that sent one packet per purchase. The port
 * keeps the same index-based purchase but uses the vanilla menu-button channel: button ids 0..99
 * are offer indices, ids from {@link #PAGE_BUTTON_BASE} are page requests. No custom packet is
 * needed.</p>
 *
 * <p>Prices are paid in the six original cap items. The achievement gates of
 * {@code GUIScreenBobmazon.Requirement} are not enforced because the port has no achievement
 * system; the requirement is still carried by every {@link BobmazonOffers.Offer} and shown in the
 * screen. All other purchase behavior (creative bypass, cap counting/removal order, crate spawn at
 * y = 300 with Gaussian x/z spread) is the original.</p>
 */
public class BobmazonMenu extends AbstractContainerMenu {
    /** Button ids at or above this value select a page; below it they are offer indices. */
    public static final int PAGE_BUTTON_BASE = 64;

    private final BobmazonOffers.CatalogKind kind;
    private int page;

    public BobmazonMenu(int id, Inventory inventory) {
        this(id, inventory, BobmazonOffers.CatalogKind.STANDARD, 0);
    }

    public BobmazonMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, readKind(data), data.readVarInt());
    }

    public BobmazonMenu(int id, Inventory inventory, BobmazonOffers.CatalogKind kind, int page) {
        super(BobmazonRegistration.MENU.get(), id);
        this.kind = kind;
        this.page = Mth.clamp(page, 0, BobmazonOffers.pageCount(kind));
    }

    private static BobmazonOffers.CatalogKind readKind(FriendlyByteBuf data) {
        int ordinal = data.readVarInt();
        BobmazonOffers.CatalogKind[] values = BobmazonOffers.CatalogKind.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : BobmazonOffers.CatalogKind.STANDARD;
    }

    public BobmazonOffers.CatalogKind kind() {
        return this.kind;
    }

    public int page() {
        return this.page;
    }

    public List<BobmazonOffers.Offer> offers() {
        return BobmazonOffers.offers(this.kind);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= PAGE_BUTTON_BASE) {
            setPage(player, id - PAGE_BUTTON_BASE);
            return true;
        }
        return purchase(player, id);
    }

    /** Applies one offer exactly like {@code ItemBobmazonPacket.Handler.onMessage}. */
    public boolean purchase(Player player, int index) {
        List<BobmazonOffers.Offer> offers = offers();
        if (index < 0 || index >= offers.size()) return false;
        ItemStack held = heldCatalog(player);
        if (held.isEmpty()) {
            message(player, "[BOBMAZON] There appears to be a mismatch between the offer you have requested and the offers that exist.");
            return false;
        }
        BobmazonOffers.Offer offer = offers.get(index);
        if (!player.isCreative() && countCaps(player) < offer.cost()) {
            message(player, "[BOBMAZON] Not enough caps!");
            return false;
        }
        payCaps(player, offer.cost());
        player.inventoryMenu.broadcastChanges();

        Level level = player.level();
        if (!level.isClientSide) {
            BobmazonCrateEntity crate = new BobmazonCrateEntity(level,
                    player.getX() + level.getRandom().nextGaussian() * 10D, 300D,
                    player.getZ() + level.getRandom().nextGaussian() * 10D, offer.stack());
            level.addFreshEntity(crate);
        }
        return true;
    }

    private void setPage(Player player, int requested) {
        this.page = Mth.clamp(requested, 0, BobmazonOffers.pageCount(this.kind));
        ItemStack held = heldCatalog(player);
        if (!held.isEmpty()) CatalogItem.setPage(held, this.kind, this.page);
    }

    private ItemStack heldCatalog(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof CatalogItem catalog && catalog.kind() == this.kind) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isCap(Item item) {
        return item == MissingItems2Registration.item("cap_fritz")
                || item == MissingItems2Registration.item("cap_korl")
                || item == MissingItems2Registration.item("cap_nuka")
                || item == MissingItems2Registration.item("cap_quantum")
                || item == MissingItems2Registration.item("cap_rad")
                || item == MissingItems2Registration.item("cap_sparkle");
    }

    private static int countCaps(Player player) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && isCap(stack.getItem())) count += stack.getCount();
        }
        return count;
    }

    private static void payCaps(Player player, int price) {
        if (price <= 0) return;
        Inventory inventory = player.getInventory();
        int remaining = price;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !isCap(stack.getItem())) continue;
            int take = Math.min(stack.getCount(), remaining);
            inventory.removeItem(i, take);
            remaining -= take;
        }
    }

    private static void message(Player player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
