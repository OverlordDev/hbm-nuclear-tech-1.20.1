package com.hbm.port.world.world2.wiaj;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Translation helpers for the WIAJ scene scripts: 1.7.10 block/ItemStack references are mapped
 * onto port registry ids and flattened block-state variants. Missing port ids resolve to air /
 * empty stacks (the original scenes only ever held visual references, never gameplay state).
 */
public final class WiajRefs {
    private WiajRefs() { }

    public record Marker(String text) {
        public static Marker of(String text) { return new Marker(text); }
    }

    public static BlockState block(String id) {
        return block(id, 0);
    }

    public static BlockState block(String id, int meta) {
        if ("minecraft:air".equals(id) || "air".equals(id)) return Blocks.AIR.defaultBlockState();
        if ("minecraft:stone".equals(id) || "stone".equals(id)) return Blocks.STONE.defaultBlockState();
        if ("minecraft:fire".equals(id) || "fire".equals(id)) return Blocks.FIRE.defaultBlockState();
        if ("minecraft:water".equals(id) || "water".equals(id)) return Blocks.WATER.defaultBlockState();
        if ("minecraft:brick_block".equals(id) || "minecraft:bricks".equals(id) || "brick_block".equals(id)) {
            return Blocks.BRICKS.defaultBlockState();
        }
        if ("minecraft:gold_block".equals(id) || "gold_block".equals(id)) return Blocks.GOLD_BLOCK.defaultBlockState();
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Block block = BuiltInRegistries.BLOCK.get(key);
        if (block == Blocks.AIR && !"minecraft:air".equals(id)) return Blocks.AIR.defaultBlockState();
        BlockState state = block.defaultBlockState();
        if (key.getPath().startsWith("plant_tall_cd")) {
            Property<?> half = state.getBlock().getStateDefinition().getProperty("half");
            if (half instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> enumProperty) {
                return setHalf(state, enumProperty, meta == 1);
            }
        }
        if (meta != 0) {
            if ("hbm:machine_detector".equals(key.toString())) {
                Property<?> powered = state.getBlock().getStateDefinition().getProperty("powered");
                if (powered instanceof net.minecraft.world.level.block.state.properties.BooleanProperty bool) {
                    return state.setValue(bool, meta != 0);
                }
            }
            Property<?> variant = state.getBlock().getStateDefinition().getProperty("meta");
            if (variant instanceof IntegerProperty integer && meta <= integer.getPossibleValues().size() - 1 + integer.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0)) {
                try {
                    return state.setValue(integer, meta);
                } catch (IllegalArgumentException ignored) {
                    // out-of-range legacy metadata keeps the default state
                }
            }
        }
        return state;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState setHalf(BlockState state, net.minecraft.world.level.block.state.properties.EnumProperty property,
                                      boolean upper) {
        Comparable value = upper
                ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
        return property.getPossibleValues().contains(value) ? state.setValue(property, value) : state;
    }

    public static ItemStack stack(String id, int count, int meta) {
        Item item = item(id);
        ItemStack stack = new ItemStack(item, count);
        if (meta != 0 && item != Items.AIR) stack.setDamageValue(meta);
        return stack;
    }

    public static ItemStack stack(String id, int count) {
        return new ItemStack(item(id), count);
    }

    public static ItemStack stack(String id) {
        return new ItemStack(item(id));
    }

    public static Item item(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == null ? Items.AIR : item;
    }

    public static CompoundTag nbt() {
        return new CompoundTag();
    }

    /** Fluent builder mirroring the anonymous-double-brace NBT blocks of the original scenes. */
    public static CompoundTag nbtDouble(CompoundTag tag, String key, double value) {
        tag.putDouble(key, value);
        return tag;
    }

    public static CompoundTag nbtInt(CompoundTag tag, String key, int value) {
        tag.putInt(key, value);
        return tag;
    }

    public static CompoundTag nbtFloat(CompoundTag tag, String key, float value) {
        tag.putFloat(key, value);
        return tag;
    }

    public static CompoundTag nbtBoolean(CompoundTag tag, String key, boolean value) {
        tag.putBoolean(key, value);
        return tag;
    }
}
