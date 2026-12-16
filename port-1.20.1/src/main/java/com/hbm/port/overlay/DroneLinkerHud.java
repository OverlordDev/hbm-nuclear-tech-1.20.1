package com.hbm.port.overlay;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The held-linker HUD of the original {@code ItemDroneLinker.onUpdate}: on the client,
 * while the linker is in hand with a stored position, it shows
 * {@code "Prev pos: x / y / z"} in slot {@code ID_DRONE} (4) with the default 1000 ms
 * from {@code displayTooltip(msg, id)}. Matched by registry id, like the port crate's
 * linker pass check, so it works for the not-yet-registered linker item class too.
 */
public final class DroneLinkerHud {
    public static final ResourceLocation LINKER_ID = new ResourceLocation("hbm", "drone_linker");
    public static final int MILLIS = 1000;

    private DroneLinkerHud() { }

    public static boolean isLinker(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return LINKER_ID.equals(id);
    }

    /** The stored previous position, or {@code null} when the linker has no tag. */
    @Nullable
    public static int[] previousPosition(@Nullable ItemStack stack) {
        if (!isLinker(stack)) return null;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("x") || !tag.contains("y") || !tag.contains("z")) return null;
        return new int[] {tag.getInt("x"), tag.getInt("y"), tag.getInt("z")};
    }

    /** The exact original HUD line, or {@code null} when nothing should be shown. */
    @Nullable
    public static String line(@Nullable ItemStack stack) {
        int[] pos = previousPosition(stack);
        if (pos == null) return null;
        return "Prev pos: " + pos[0] + " / " + pos[1] + " / " + pos[2];
    }
}
