package com.hbm.port.block.jungle;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Port of {@code com.hbm.items.special.ItemBookLore}: the lore booklet. Right click opens
 * {@link BookLoreScreen} on the client; the book is selected by the {@code k} NBT string,
 * {@code p} is the page count, {@code cov_col}/{@code tit_col} the cover and title colours,
 * and page {@code n} may carry format args in its {@code pn} compound ({@code a1}, {@code a2}, ...).
 */
public final class BookLoreItem extends Item {
    public BookLoreItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BookLoreScreen.open(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return pageKey(keyOf(stack), "name");
    }

    private static String keyOf(ItemStack stack) {
        if (!stack.hasTag()) return "test";
        String key = stack.getTag().getString("k");
        return key.isEmpty() ? "test" : key;
    }

    /** {@code book_lore.<key>.<suffix>} with the {@code test} fallback of the original. */
    public static String pageKey(String key, String suffix) {
        return "book_lore." + (key == null || key.isEmpty() ? "test" : key) + "." + suffix;
    }

    /** The book key of a stack, {@code test} when the tag or the key is missing. */
    public static String keyOfBook(ItemStack stack) {
        return keyOf(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) return;
        String key = stack.getTag().getString("k");
        if (key.isEmpty()) return;
        String authorKey = pageKey(key, "author");
        String author = Component.translatable(authorKey).getString();
        if (!author.equals(authorKey)) {
            tooltip.add(Component.translatable("book_lore.author", author));
        }
    }

    /** {@code ItemBookLore.createBook}. */
    public static ItemStack createBook(String key, int pages, int colorCov, int colorTit) {
        ItemStack book = new ItemStack(Jungle2Registration.BOOK_LORE.get());
        var tag = book.getOrCreateTag();
        tag.putString("k", key);
        tag.putShort("p", (short) pages);
        tag.putInt("cov_col", colorCov);
        tag.putInt("tit_col", colorTit);
        return book;
    }

    /** {@code ItemBookLore.addArgs}. */
    public static void addArgs(ItemStack book, int page, String... args) {
        if (!book.hasTag()) return;
        var data = book.getTag().getCompound("p" + page);
        for (int i = 0; i < args.length; i++) data.putString("a" + (i + 1), args[i]);
        book.getTag().put("p" + page, data);
    }

    /** {@code GUIBookLore}: {@code ceil(pages / 2) - 1} spread index of the last spread. */
    public static int maxPage(int pages) {
        return (int) Math.ceil(pages / 2D) - 1;
    }

    /** The ordered {@code a1..an} format args stored on one page. */
    public static List<String> pageArgs(ItemStack stack, int page) {
        List<String> args = new ArrayList<>();
        if (!stack.hasTag()) return args;
        var tag = stack.getTag().getCompound("p" + page);
        int index = 1;
        String arg = tag.getString("a1");
        while (!arg.isEmpty()) {
            args.add(arg);
            index++;
            arg = tag.getString("a" + index);
        }
        return args;
    }

    /** {@code HbmChestContents.generateOfficeBook}: one of five office books, cover 0x6BC8FF, title 0x0A0A0A. */
    public static ItemStack createOfficeBook(Random rand) {
        String key;
        int pages;
        switch (rand.nextInt(5)) {
            case 0 -> { key = "resignation_note"; pages = 3; }
            case 1 -> { key = "memo_stocks"; pages = 1; }
            case 2 -> { key = "memo_schrab_gsa"; pages = 2; }
            case 3 -> { key = "memo_schrab_rd"; pages = 4; }
            default -> { key = "memo_schrab_nuke"; pages = 3; }
        }
        return createBook(key, pages, 0x6BC8FF, 0x0A0A0A);
    }

    /** {@code HbmChestContents.generateLabBook}: one of five lab books, cover 0x1E1E1E, title 0x46EA44. */
    public static ItemStack createLabBook(Random rand) {
        String key;
        int pages;
        switch (rand.nextInt(5)) {
            case 0 -> { key = "bf_bomb_1"; pages = 4; }
            case 1 -> { key = "bf_bomb_2"; pages = 6; }
            case 2 -> { key = "bf_bomb_3"; pages = 6; }
            case 3 -> { key = "bf_bomb_4"; pages = 5; }
            default -> { key = "bf_bomb_5"; pages = 9; }
        }
        return createBook(key, pages, 0x1E1E1E, 0x46EA44);
    }
}
