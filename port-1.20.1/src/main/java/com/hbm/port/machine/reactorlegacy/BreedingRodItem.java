package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.machine.ItemBreedingRod} / {@code BreedingRodType}.
 *
 * <p>1.7.10 stored the rod type in the item damage of one {@code rod}, one {@code rod_dual} and
 * one {@code rod_quad} item. 1.20.1 has no item damage, so every type/size pair is its own item id,
 * exactly as the port's ZIRNOX rod family does. The ids keep the original type order and names:
 * {@code rod_lithium}, {@code rod_dual_lithium}, {@code rod_quad_lithium}, and so on. The original
 * {@code containerItem} (the empty rod of the same size) is preserved where the empty rod item
 * exists in {@code MissingItems2Registration}.</p>
 */
public class BreedingRodItem extends Item {
    /** {@code ItemBreedingRod.BreedingRodType}, declaration order kept. */
    public enum Type {
        LITHIUM, TRITIUM, CO, CO60, TH232, THF, U235, NP237, U238, PU238, PU239, RGP, WASTE,
        LEAD, URANIUM, RA226, AC227;

        public String id() { return this.name().toLowerCase(Locale.ROOT); }
    }

    /** The three rod sizes; the prefix is the original item name before the type suffix. */
    public enum Size {
        SINGLE("rod_"), DUAL("rod_dual_"), QUAD("rod_quad_");

        private final String prefix;

        Size(String prefix) { this.prefix = prefix; }

        public String id(Type type) { return this.prefix + type.id(); }
    }

    private final Type type;
    private final Size size;

    public BreedingRodItem(Properties properties, Type type, Size size) {
        super(properties);
        this.type = type;
        this.size = size;
    }

    public Type type() { return this.type; }
    public Size size() { return this.size; }

    /** The original {@code setContainerItem} empty rod for this size, resolved lazily. */
    private Item emptyRod() {
        return MissingItems2Registration.item(switch (this.size) {
            case SINGLE -> "rod_empty";
            case DUAL -> "rod_dual_empty";
            case QUAD -> "rod_quad_empty";
        });
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return this.emptyRod() != null;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        Item empty = this.emptyRod();
        return empty == null ? ItemStack.EMPTY : new ItemStack(empty);
    }
}
