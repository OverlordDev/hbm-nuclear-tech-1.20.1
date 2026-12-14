package com.hbm.port.block.bomb.multi;

import com.hbm.port.material.missing2.MissingItems2Registration;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Component gating and payload table of {@code TileEntityBombMulti} (tile entity id 278,
 * {@code tileentity_bombmulti}) and {@code BlockBombMulti} ({@code bomb_multi}), shared by the
 * block entity (server gating), the menu and the screen.
 *
 * <p>The original {@code isLoaded()} required a TNT block in slots 0, 1, 3 and 4 (the four outer
 * casing slots); slots 2 and 5 are the two payload slots read by {@code return2type()} and
 * {@code return5type()}:</p>
 *
 * <table>
 *   <tr><th>type</th><th>item</th><th>effect in {@code igniteTestBomb}</th></tr>
 *   <tr><td>1</td><td>{@code Items.gunpowder}</td><td>{@code explosionValue += 1.0F}</td></tr>
 *   <tr><td>2</td><td>{@code Blocks.tnt} item</td><td>{@code explosionValue += 4.0F}</td></tr>
 *   <tr><td>3</td><td>{@code ModItems.pellet_cluster}</td><td>{@code clusterCount += 50}</td></tr>
 *   <tr><td>4</td><td>{@code ModItems.powder_fire}</td><td>{@code fireRadius += 10}</td></tr>
 *   <tr><td>5</td><td>{@code ModItems.powder_poison}</td><td>{@code poisonRadius += 15}</td></tr>
 *   <tr><td>6</td><td>{@code ModItems.pellet_gas}</td><td>{@code gasCloud += 50}</td></tr>
 *   <tr><td>0</td><td>anything else / empty</td><td>no modifier</td></tr>
 * </table>
 *
 * <p>The base explosion value is {@code BombMulti.explosionBaseValue = 8.0F}, so the vanilla
 * explosion strength ranges from 8.0F (no blast payload) to 16.0F (TNT in both payload slots).
 * Unlike the four {@code nuke_*} blocks, {@code bomb_multi} never spawned an
 * {@code EntityNukeExplosionMK5}: its blast is a plain {@code ExplosionLarge.explode} /
 * {@code world.createExplosion(null, x, y, z, explosionValue, true)}, and its "fallout" is the
 * poison/waste pass of {@code ExplosionNukeGeneric.wasteNoSchrab}.</p>
 */
public final class BombMultiLogic {
    /** {@code TileEntityBombMulti.slots}: six slots, stack limit 1. */
    public static final int SLOTS = 6;
    /** Slots that must hold a TNT block for {@code isLoaded()}. */
    public static final int[] TNT_SLOTS = {0, 1, 3, 4};
    /** Slot read by {@code return2type()}. */
    public static final int PAYLOAD_SLOT_A = 2;
    /** Slot read by {@code return5type()}. */
    public static final int PAYLOAD_SLOT_B = 5;

    /** {@code BombMulti.explosionBaseValue = 8.0F}. */
    public static final float EXPLOSION_BASE_VALUE = 8.0F;
    /** {@code getInventoryStackLimit() = 1}. */
    public static final int STACK_LIMIT = 1;

    /** {@code return2type/5type} results. */
    public static final int TYPE_NONE = 0;
    public static final int TYPE_GUNPOWDER = 1;
    public static final int TYPE_TNT = 2;
    public static final int TYPE_CLUSTER = 3;
    public static final int TYPE_FIRE = 4;
    public static final int TYPE_POISON = 5;
    public static final int TYPE_GAS = 6;

    /** Type 1: {@code explosionValue += 1.0F}. */
    public static final float GUNPOWDER_EXPLOSION_BONUS = 1.0F;
    /** Type 2: {@code explosionValue += 4.0F}. */
    public static final float TNT_EXPLOSION_BONUS = 4.0F;
    /** Type 3: {@code clusterCount += 50}. */
    public static final int CLUSTER_PER_PAYLOAD = 50;
    /** Type 4: {@code fireRadius += 10}. */
    public static final int FIRE_RADIUS_PER_PAYLOAD = 10;
    /** Type 5: {@code poisonRadius += 15}. */
    public static final int POISON_RADIUS_PER_PAYLOAD = 15;
    /** Type 6: {@code gasCloud += 50}. */
    public static final int GAS_CLOUD_PER_PAYLOAD = 50;

    /**
     * The four numbers {@code igniteTestBomb} derives from the two payload slots:
     * {@code explosionValue}, {@code clusterCount}, {@code fireRadius}, {@code poisonRadius} and
     * {@code gasCloud}, in the original declaration order.
     */
    public record Payload(float explosionValue, int clusterCount, int fireRadius, int poisonRadius,
            int gasCloud) { }

    private BombMultiLogic() { }

    /** {@code TileEntityBombMulti.isLoaded()}: TNT in slots 0, 1, 3 and 4. */
    public static boolean isLoaded(Container container) {
        for (int slot : TNT_SLOTS) {
            if (!container.getItem(slot).is(Items.TNT)) return false;
        }
        return true;
    }

    /**
     * {@code return2type()} / {@code return5type()} for one payload slot: gunpowder 1, TNT 2,
     * {@code pellet_cluster} 3, {@code powder_fire} 4, {@code powder_poison} 5,
     * {@code pellet_gas} 6, everything else 0.
     */
    public static int payloadType(Container container, int slot) {
        if (slot < 0 || slot >= container.getContainerSize()) return TYPE_NONE;
        return payloadType(container.getItem(slot));
    }

    /** The payload type of a single stack, as tested by {@code return2type/5type}. */
    public static int payloadType(ItemStack stack) {
        if (stack.isEmpty()) return TYPE_NONE;
        Item item = stack.getItem();
        if (item == Items.GUNPOWDER) return TYPE_GUNPOWDER;
        if (item == Items.TNT) return TYPE_TNT;
        if (item == MissingItems2Registration.item("pellet_cluster")) return TYPE_CLUSTER;
        if (item == MissingItems2Registration.item("powder_fire")) return TYPE_FIRE;
        if (item == MissingItems2Registration.item("powder_poison")) return TYPE_POISON;
        if (item == MissingItems2Registration.item("pellet_gas")) return TYPE_GAS;
        return TYPE_NONE;
    }

    /** The representative stack of a payload type; type 0 is {@link ItemStack#EMPTY}. */
    public static ItemStack stackForType(int type) {
        return switch (type) {
            case TYPE_GUNPOWDER -> new ItemStack(Items.GUNPOWDER);
            case TYPE_TNT -> new ItemStack(Items.TNT);
            case TYPE_CLUSTER -> new ItemStack(MissingItems2Registration.item("pellet_cluster"));
            case TYPE_FIRE -> new ItemStack(MissingItems2Registration.item("powder_fire"));
            case TYPE_POISON -> new ItemStack(MissingItems2Registration.item("powder_poison"));
            case TYPE_GAS -> new ItemStack(MissingItems2Registration.item("pellet_gas"));
            default -> ItemStack.EMPTY;
        };
    }

    /** The {@code igniteTestBomb} modifier block for one payload slot (its two switches). */
    public static Payload accumulate(Payload base, int type) {
        float explosion = base.explosionValue();
        int cluster = base.clusterCount();
        int fire = base.fireRadius();
        int poison = base.poisonRadius();
        int gas = base.gasCloud();
        switch (type) {
            case TYPE_GUNPOWDER -> explosion += GUNPOWDER_EXPLOSION_BONUS;
            case TYPE_TNT -> explosion += TNT_EXPLOSION_BONUS;
            case TYPE_CLUSTER -> cluster += CLUSTER_PER_PAYLOAD;
            case TYPE_FIRE -> fire += FIRE_RADIUS_PER_PAYLOAD;
            case TYPE_POISON -> poison += POISON_RADIUS_PER_PAYLOAD;
            case TYPE_GAS -> gas += GAS_CLOUD_PER_PAYLOAD;
            default -> { }
        }
        return new Payload(explosion, cluster, fire, poison, gas);
    }

    /** The full {@code igniteTestBomb} payload computation for a six-slot container. */
    public static Payload payload(Container container) {
        Payload payload = new Payload(EXPLOSION_BASE_VALUE, 0, 0, 0, 0);
        payload = accumulate(payload, payloadType(container, PAYLOAD_SLOT_A));
        payload = accumulate(payload, payloadType(container, PAYLOAD_SLOT_B));
        return payload;
    }

    /**
     * The 18x18 indicator sprite row {@code GUIBombMulti} draws at {@code (guiLeft + 124,
     * guiTop + 34)} from the {@code bombGeneric.png} sheet at {@code u = 176}:
     * {@code return2type() == return5type()} draws row {@code type - 1} for types 1..6 and nothing
     * for type 0; different types draw row 7 (the mismatch icon). {@code -1} means draw nothing.
     */
    public static int indicatorRow(int type2, int type5) {
        if (type2 == type5) {
            return type2 >= TYPE_GUNPOWDER && type2 <= TYPE_GAS ? type2 - 1 : -1;
        }
        return 7;
    }
}
