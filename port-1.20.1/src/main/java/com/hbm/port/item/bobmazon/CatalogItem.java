package com.hbm.port.item.bobmazon;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.items.tool.ItemCatalog}.
 *
 * <p>Right click opens the offer screen. The 1.7.10 catalog kept no item state at all, so the
 * numeric page is a port extension stored in the stack's {@code page} tag: the screen opens on the
 * stored page and the server clamps and writes the page back when the next/previous button is
 * used. This keeps the page across closing the screen without changing the original item data
 * contract, and gives {@code /give} stacks a well-defined starting page.</p>
 */
public class CatalogItem extends Item {
    public static final String TAG_PAGE = "page";

    private final BobmazonOffers.CatalogKind kind;

    public CatalogItem(BobmazonOffers.CatalogKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public BobmazonOffers.CatalogKind kind() {
        return this.kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int page = getPage(stack, this.kind);
            NetworkHooks.openScreen(serverPlayer,
                    new SimpleMenuProvider((id, inventory, p) -> new BobmazonMenu(id, inventory, this.kind, page),
                            Component.translatable(this.getDescriptionId(stack))),
                    buffer -> {
                        buffer.writeVarInt(this.kind.ordinal());
                        buffer.writeVarInt(page);
                    });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.kind == BobmazonOffers.CatalogKind.SPECIAL) {
            tooltip.add(Component.literal("For a guide on how to obtain this, visit https://bit.ly/2TPgcqT"));
            tooltip.add(Component.literal("No tricks this time, i promise."));
        }
    }

    public static int getPage(ItemStack stack, BobmazonOffers.CatalogKind kind) {
        CompoundTag tag = stack.getTag();
        int page = tag == null ? 0 : tag.getInt(TAG_PAGE);
        return Mth.clamp(page, 0, BobmazonOffers.pageCount(kind));
    }

    public static void setPage(ItemStack stack, BobmazonOffers.CatalogKind kind, int page) {
        stack.getOrCreateTag().putInt(TAG_PAGE, Mth.clamp(page, 0, BobmazonOffers.pageCount(kind)));
    }
}
