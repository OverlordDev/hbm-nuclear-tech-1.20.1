package com.hbm.port.world.loot;

import com.hbm.port.block.ladders.LaddersRegistration;
import com.hbm.port.block.ladders.LootPile;
import com.hbm.port.weapon.EnumAmmo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.util.LootGenerator}: fills a {@link LootPile} pile with one
 * of the fourteen named layouts.
 *
 * <p>Every layout consumes the RNG in the original order and writes the original offsets,
 * including the {@code addItemWithDeviation} gaussian scatter (sigma 0.02 on x/z).
 * {@link #applyLoot} dispatches on the name and falls back to bones for unknown names,
 * like the original switch. Two layouts cannot produce items in the port and are kept as
 * documented no-ops: {@code LOOT_BOOKLET} needs the lore-book item
 * ({@code ItemBookLore.createBook}), which has no port equivalent, and {@code LOOT_METEOR}
 * needs the MKU crafting handler, also unported. The flare-gun layout resolves its gun and
 * G26 flare ammunition by port id / {@code EnumAmmo}; neither exists yet, so it adds
 * nothing while still consuming its count rolls.</p>
 */
public final class LootGenerator {
    public static final String LOOT_BOOKLET = "LOOT_BOOKLET";
    public static final String LOOT_CAPNUKE = "LOOT_CAPNUKE";
    public static final String LOOT_MEDICINE = "LOOT_MEDICINE";
    public static final String LOOT_CAPSTASH = "LOOT_CAPSTASH";
    public static final String LOOT_MAKESHIFT_GUN = "LOOT_MAKESHIFT_GUN";
    public static final String LOOT_NUKE_STORAGE = "LOOT_NUKE_STORAGE";
    public static final String LOOT_BONES = "LOOT_BONES";
    public static final String LOOT_GLYPHID_HIVE = "LOOT_GLYPHID_HIVE";
    public static final String LOOT_METEOR = "LOOT_METEOR";
    public static final String LOOT_FLAREGUN = "LOOT_FLAREGUN";
    public static final String LOOT_SHIT = "LOOT_SHIT";
    public static final String LOOT_MECHANICAL = "LOOT_MECHANICAL";
    public static final String LOOT_GEAR = "LOOT_GEAR";
    public static final String LOOT_SUPPLIES = "LOOT_SUPPLIES";

    /** {@code LootGenerator.getLootNames}, original order (MECHANICAL before SHIT). */
    public static String[] getLootNames() {
        return new String[] {
            LOOT_BOOKLET, LOOT_CAPNUKE, LOOT_MEDICINE, LOOT_CAPSTASH, LOOT_MAKESHIFT_GUN,
            LOOT_NUKE_STORAGE, LOOT_BONES, LOOT_GLYPHID_HIVE, LOOT_METEOR, LOOT_FLAREGUN,
            LOOT_MECHANICAL, LOOT_SHIT, LOOT_GEAR, LOOT_SUPPLIES
        };
    }

    /** {@code LootGenerator.setBlock}: place the loot pile block. */
    public static void setBlock(LevelAccessor level, BlockPos pos) {
        level.setBlock(pos, LaddersRegistration.LOOT.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /** {@code LootGenerator.applyLoot} with the level's own random source. */
    public static void applyLoot(LevelAccessor level, BlockPos pos, String name) {
        applyLoot(level, pos, name, level.getRandom());
    }

    /** {@code LootGenerator.applyLoot(World, x, y, z, name)}; unknown names fall back to bones. */
    public static void applyLoot(LevelAccessor level, BlockPos pos, String name, RandomSource rand) {
        switch (name) {
            case LOOT_BOOKLET -> lootBooklet(level, pos, rand);
            case LOOT_CAPNUKE -> lootCapNuke(level, pos, rand);
            case LOOT_MEDICINE -> lootMedicine(level, pos, rand);
            case LOOT_CAPSTASH -> lootCapStash(level, pos, rand);
            case LOOT_MAKESHIFT_GUN -> lootMakeshiftGun(level, pos, rand);
            case LOOT_NUKE_STORAGE -> lootNukeStorage(level, pos, rand);
            case LOOT_BONES -> lootBones(level, pos, rand);
            case LOOT_GLYPHID_HIVE -> lootGlyphidHive(level, pos, rand);
            case LOOT_METEOR -> lootBookMeteor(level, pos, rand);
            case LOOT_FLAREGUN -> lootFlareGun(level, pos, rand);
            case LOOT_SHIT -> lootShit(level, pos, rand);
            case LOOT_MECHANICAL -> lootMechanical(level, pos, rand);
            case LOOT_GEAR -> lootGear(level, pos, rand);
            case LOOT_SUPPLIES -> lootSupplies(level, pos, rand);
            default -> lootBones(level, pos, rand);
        }
        if (level instanceof Level realLevel) {
            realLevel.sendBlockUpdated(pos, realLevel.getBlockState(pos), realLevel.getBlockState(pos), Block.UPDATE_CLIENTS);
        }
    }

    public static void addItemWithDeviation(LootPile loot, RandomSource rand, ItemStack stack, double x, double y, double z) {
        if (stack == null) return;
        loot.addItem(stack, x + rand.nextGaussian() * 0.02, y, z + rand.nextGaussian() * 0.02);
    }

    /** The empty pile at a position, or {@code null} when it is missing or already filled. */
    private static LootPile emptyPile(LevelAccessor level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LootPile loot && loot.items().isEmpty()) return loot;
        return null;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == Items.AIR ? null : item;
    }

    private static void addDeviationById(LootPile loot, RandomSource rand, String id, int count, double x, double y, double z) {
        Item item = item(id);
        if (item != null) addItemWithDeviation(loot, rand, new ItemStack(item, count), x, y, z);
    }

    /** {@code lootBooklet}: lore book "beacon" — no port item exists, so the pile stays empty. */
    public static void lootBooklet(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;
        Item book = item("hbm:book_lore");
        if (book != null) loot.addItem(new ItemStack(book), 0, 0, 0);
    }

    /** {@code lootCapNuke}: one nuke/rocket round, 4+6 cap pairs and 2 stimpaks. */
    public static void lootCapNuke(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        ItemStack round = new ItemStack(rand.nextInt(5) == 0
                ? EnumAmmo.NUKE_STANDARD.asItem() : EnumAmmo.ROCKET_HEAT.asItem());
        loot.addItem(round, -0.25, 0, -0.125);
        for (int i = 0; i < 4; i++) {
            addDeviationById(loot, rand, "hbm:cap_nuka", 2, 0.125, i * 0.03125, 0.25);
        }
        for (int i = 0; i < 2; i++) {
            addDeviationById(loot, rand, "hbm:syringe_metal_stimpak", 1, -0.25, i * 0.03125, 0.25);
        }
        for (int i = 0; i < 6; i++) {
            addDeviationById(loot, rand, "hbm:cap_nuka", 2, 0.125, i * 0.03125, -0.25);
        }
    }

    /** {@code lootMedicine}: four syringe-pool draws and one pill-pool draw. */
    public static void lootMedicine(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        for (int i = 0; i < 4; i++) {
            addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MED_SYRINGE, rand), 0.125, i * 0.03125, 0.25);
        }
        addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MED_PILLS, rand), -0.25, 0, -0.125);
    }

    /** {@code lootCapStash}: a 3x3 grid of 3-7 cap-pool draws each. */
    public static void lootCapStash(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int count = rand.nextInt(5) + 3;
                for (int k = 0; k < count; k++) {
                    addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_CAPS, rand), i * 0.3125, k * 0.03125, j * 0.3125);
                }
            }
        }
    }

    /** {@code lootMakeshiftGun}: gun/wrench/plates/wire draws in the original order. */
    public static void lootMakeshiftGun(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        boolean r = rand.nextBoolean();
        if (r) {
            addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MAKESHIFT_GUN, rand), 0.125, 0.025, 0.25);
        }
        if (!r || rand.nextBoolean()) {
            addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MAKESHIFT_WRENCH, rand), -0.25, 0, -0.28125);
        }
        int count = rand.nextInt(2) + 1;
        for (int i = 0; i < count; i++) {
            addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MAKESHIFT_PLATES, rand), -0.25, i * 0.03125, 0.3125);
        }
        count = rand.nextInt(2) + 2;
        for (int i = 0; i < count; i++) {
            addItemWithDeviation(loot, rand, LootPool.getStack(LootPoolsPile.POOL_PILE_MAKESHIFT_WIRE, rand), 0.25, i * 0.03125, 0.1875);
        }
    }

    /** {@code lootNukeStorage}: a 4x4 grid, each cell filled on a coin flip. */
    public static void lootNukeStorage(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                if (rand.nextBoolean()) {
                    loot.addItem(LootPool.getStack(LootPoolsPile.POOL_PILE_NUKE_STORAGE, rand), -0.375 + i * 0.25, 0, -0.375 + j * 0.25);
                }
            }
        }
    }

    /** {@code lootBones}: 3-5 bone-pool draws scattered over the pile. */
    public static void lootBones(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(3) + 3;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_BONES, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }

    /** {@code lootGlyphidHive}: 3-5 hive-pool draws scattered over the pile (the nest loot). */
    public static void lootGlyphidHive(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(3) + 3;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_HIVE, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }

    /** {@code lootBookMeteor}: MKU item + book — the MKU handler is unported, so this is a no-op. */
    public static void lootBookMeteor(LevelAccessor level, BlockPos pos, RandomSource rand) {
        // MKUCraftingHandler (getMKUItem/generateBook) has no port equivalent yet.
    }

    /** {@code lootBookLore}: a given book, 2-4 plain books and 1-2 paper. */
    public static void lootBookLore(LevelAccessor level, BlockPos pos, RandomSource rand, ItemStack book) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        addItemWithDeviation(loot, rand, book, 0, 0, -0.25);
        int count = rand.nextInt(3) + 2;
        for (int k = 0; k < count; k++) {
            addItemWithDeviation(loot, rand, new ItemStack(Items.BOOK), -0.25, k * 0.03125, 0.25);
        }
        count = rand.nextInt(2) + 1;
        for (int k = 0; k < count; k++) {
            addItemWithDeviation(loot, rand, new ItemStack(Items.PAPER), 0.25, k * 0.03125, 0.125);
        }
    }

    /** {@code lootFlareGun}: flare gun + G26 rounds; neither port item exists yet. */
    public static void lootFlareGun(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        addDeviationById(loot, rand, "hbm:gun_flaregun", 1, 0, 0, -0.25);
        int count = rand.nextInt(3) + 2;
        for (int k = 0; k < count; k++) {
            EnumAmmo flare = EnumAmmo.byId("g26_flare");
            if (flare != null) addItemWithDeviation(loot, rand, new ItemStack(flare.asItem()), -0.25, k * 0.03125, 0.25);
            else rand.nextGaussian();
        }
        count = rand.nextInt(1) + 1;
        for (int k = 0; k < count; k++) {
            EnumAmmo flare = EnumAmmo.byId(rand.nextBoolean() ? "g26_flare_supply" : "g26_flare_weapon");
            if (flare != null) {
                addItemWithDeviation(loot, rand, new ItemStack(flare.asItem()), 0.25, k * 0.03125, 0.125);
            } else {
                rand.nextGaussian();
            }
        }
    }

    /** {@code lootShit}: 3-5 garbage-pool draws. */
    public static void lootShit(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(3) + 3;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_OF_GARBAGE, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }

    /** {@code lootMechanical}: 1-6 mechanical-pool draws. */
    public static void lootMechanical(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(6) + 1;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_MECHANICAL, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }

    /** {@code lootGear}: 1-6 gear-pool draws. */
    public static void lootGear(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(6) + 1;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_GEAR, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }

    /** {@code lootSupplies}: 4-6 supplies-pool draws. */
    public static void lootSupplies(LevelAccessor level, BlockPos pos, RandomSource rand) {
        LootPile loot = emptyPile(level, pos);
        if (loot == null) return;

        int limit = rand.nextInt(3) + 4;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = LootPool.getStack(LootPoolsPile.POOL_PILE_SUPPLIES, rand);
            addItemWithDeviation(loot, rand, stack, rand.nextDouble() - 0.5, i * 0.03125, rand.nextDouble() - 0.5);
        }
    }
}
