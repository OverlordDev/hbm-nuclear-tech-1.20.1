package com.hbm.port.item.loot2;

import com.hbm.port.missile.assembly.ItemCustomMissilePart;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.Rarity;
import com.hbm.port.missile.assembly.MissileParts;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemLootCrate}: stack size 1, right click gives one
 * random custom missile part from {@code list10}/{@code list15}/{@code listMisc} and consumes
 * the crate. The original lists were populated by {@code ItemCustomMissilePart.setRarity}:
 * fuselages with top size 10 go to list10, top size 15 to list15, every other part with a
 * rarity goes to listMisc; parts without rarity never enter a list. The port's
 * {@link MissileParts} table is complete, so the three lists are derived from its registered
 * parts in table order, applying the exact same filter. Rarity acceptance probabilities are the
 * original 1 / 1-in-5 / 1-in-10 / 1-in-25 / 1-in-50 / 1-in-100 loop.
 */
public class LootCrateItem extends Item {
    public enum Kind { LOOT_10, LOOT_15, LOOT_MISC }

    private static final Random RAND = new Random();
    private static List<ItemCustomMissilePart> list10;
    private static List<ItemCustomMissilePart> list15;
    private static List<ItemCustomMissilePart> listMisc;

    private final Kind kind;

    public LootCrateItem(Kind kind) {
        super(new Item.Properties().stacksTo(1));
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    private static synchronized void initLists() {
        if (list10 != null) return;
        List<ItemCustomMissilePart> ten = new ArrayList<>();
        List<ItemCustomMissilePart> fifteen = new ArrayList<>();
        List<ItemCustomMissilePart> misc = new ArrayList<>();
        for (var object : MissileParts.all()) {
            if (!(object.get() instanceof ItemCustomMissilePart part) || part.rarity == null) continue;
            if (part.type == PartType.FUSELAGE) {
                if (part.top == PartSize.SIZE_10) ten.add(part);
                if (part.top == PartSize.SIZE_15) fifteen.add(part);
            } else {
                misc.add(part);
            }
        }
        list10 = List.copyOf(ten);
        list15 = List.copyOf(fifteen);
        listMisc = List.copyOf(misc);
    }

    /** The three original lists in table order. */
    public static List<ItemCustomMissilePart> list(Kind kind) {
        initLists();
        return switch (kind) {
            case LOOT_10 -> list10;
            case LOOT_15 -> list15;
            case LOOT_MISC -> listMisc;
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        List<ItemCustomMissilePart> parts = list(this.kind);
        if (!parts.isEmpty()) {
            ItemStack loot = new ItemStack(choose(parts));
            if (!player.getInventory().add(loot)) player.drop(loot, false);
        }
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    /** Original {@code choose}: rejection-sample until the rarity roll accepts. */
    static ItemCustomMissilePart choose(List<ItemCustomMissilePart> parts) {
        return choose(parts, RAND);
    }

    /** Same acceptance rules with a supplied random source (tests). */
    static ItemCustomMissilePart choose(List<ItemCustomMissilePart> parts, Random random) {
        while (true) {
            ItemCustomMissilePart item = parts.get(random.nextInt(parts.size()));
            if (item.rarity == null) return item;
            switch (item.rarity) {
                case COMMON -> { return item; }
                case UNCOMMON -> { if (random.nextInt(5) == 0) return item; }
                case RARE -> { if (random.nextInt(10) == 0) return item; }
                case EPIC -> { if (random.nextInt(25) == 0) return item; }
                case LEGENDARY -> { if (random.nextInt(50) == 0) return item; }
                case SEWS_CLOTHES_AND_SUCKS_HORSE_COCK -> { if (random.nextInt(100) == 0) return item; }
            }
        }
    }
}
