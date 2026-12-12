package com.hbm.port.machine.foundry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Port of {@code com.hbm.items.machine.ItemMold}. The original item had ~28 damage-value molds;
 * this slice ports the shape molds whose output item tags exist in the 1.20.1 port. The multi-output
 * molds (blades, stamps, casings, gun barrels, receivers, mechanisms, stocks, grips) are omitted
 * because their output item set is not ported yet.
 */
public class ItemMold extends Item {
    public static final int SMALL = 0;
    public static final int LARGE = 1;

    public static final List<Mold> MOLDS = new ArrayList<>();
    private static final Map<Integer, Mold> BY_ID = new HashMap<>();

    static {
        register(new MoldShape(0, SMALL, "nugget", MoltenShapes.NUGGET, 1));
        register(new MoldShape(1, SMALL, "billet", MoltenShapes.BILLET, 1));
        register(new MoldShape(2, SMALL, "ingot", MoltenShapes.INGOT, 1));
        register(new MoldShape(3, SMALL, "plate", MoltenShapes.PLATE, 1));
        register(new MoldShape(4, SMALL, "wire", MoltenShapes.WIRE, 8));
        register(new MoldShape(19, SMALL, "plate_cast", MoltenShapes.CASTPLATE, 1));
        register(new MoldShape(20, SMALL, "wire_dense", MoltenShapes.DENSEWIRE, 1));
        register(new MoldShape(8, SMALL, "shell", MoltenShapes.SHELL, 1));
        register(new MoldShape(9, SMALL, "pipe", MoltenShapes.PIPE, 1));
        register(new MoldShape(10, LARGE, "ingots", MoltenShapes.INGOT, 9));
        register(new MoldShape(11, LARGE, "plates", MoltenShapes.PLATE, 9));
        register(new MoldShape(13, LARGE, "plates_cast", MoltenShapes.CASTPLATE, 3));
        register(new MoldShape(21, LARGE, "wires_dense", MoltenShapes.DENSEWIRE, 9));
        register(new MoldBlock(12, LARGE, "block", MoltenShapes.BLOCK));
    }

    public ItemMold(Properties properties) { super(properties); }

    private static void register(Mold mold) {
        MOLDS.add(mold);
        BY_ID.put(mold.id, mold);
    }

    public static Mold moldById(int id) { return BY_ID.get(id); }

    public static Mold getMold(ItemStack stack) {
        Mold mold = BY_ID.get(stack.getDamageValue());
        return mold != null ? mold : MOLDS.get(0);
    }

    public static ItemStack stackFor(Mold mold) {
        ItemStack stack = new ItemStack(FoundryRegistration.MOLD);
        stack.setDamageValue(mold.id);
        return stack;
    }

    public static abstract class Mold {
        public final int id;
        public final int size;
        public final String name;

        protected Mold(int id, int size, String name) {
            this.id = id;
            this.size = size;
            this.name = name;
        }

        public abstract ItemStack getOutput(MoltenMaterial material);
        public abstract int getCost();
        public abstract Component getTitle();
    }

    public static class MoldShape extends Mold {
        public final MoltenShapes shape;
        public final int amount;

        public MoldShape(int id, int size, String name, MoltenShapes shape, int amount) {
            super(id, size, name);
            this.shape = shape;
            this.amount = amount;
        }

        @Override public ItemStack getOutput(MoltenMaterial material) {
            return MoltenMaterials.castOutput(shape, material, amount);
        }

        @Override public int getCost() { return shape.q(amount); }

        @Override public Component getTitle() {
            return Component.translatable("shape." + shape.legacyName()).append(" x" + amount);
        }
    }

    public static class MoldBlock extends MoldShape {
        private static final Map<MoltenMaterial, Supplier<ItemStack>> OVERRIDES = new HashMap<>();

        static {
            OVERRIDES.put(MoltenMaterials.STONE, () -> new ItemStack(Blocks.STONE));
            OVERRIDES.put(MoltenMaterials.OBSIDIAN, () -> new ItemStack(Blocks.OBSIDIAN));
        }

        public MoldBlock(int id, int size, String name, MoltenShapes shape) {
            super(id, size, name, shape, 1);
        }

        @Override public ItemStack getOutput(MoltenMaterial material) {
            Supplier<ItemStack> override = OVERRIDES.get(material);
            return override != null ? override.get() : super.getOutput(material);
        }
    }

    /** Title line shown by the casting blocks, matching the original item tooltip. */
    public static Component moldName(Mold mold) {
        String key = mold.size == SMALL ? "block.hbm.foundry_mold" : "block.hbm.foundry_basin";
        return Component.translatable(key).withStyle(mold.size == SMALL ? ChatFormatting.GOLD : ChatFormatting.RED);
    }
}
