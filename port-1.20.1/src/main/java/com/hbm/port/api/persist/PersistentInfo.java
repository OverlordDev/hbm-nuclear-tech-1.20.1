package com.hbm.port.api.persist;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The tooltip dispatch of the original {@code ItemBlockBase.addInformation}, plus the tank
 * line shared by the barrel-family machines.
 *
 * <p>The gate is the original one: the provider only runs when the stack tag actually
 * contains the {@code persistent} sub-compound. The oil drills write their data flat (see
 * {@link IPersistentNBT}), so their provider lines never display, exactly as in 1.7.10.</p>
 */
public final class PersistentInfo {

    private PersistentInfo() { }

    /** The {@code persistent} sub-compound of a stack tag, or {@code null} when absent. */
    @Nullable
    public static CompoundTag persistentTag(ItemStack stack) {
        return stack.getTagElement(IPersistentNBT.NBT_PERSISTENT_KEY);
    }

    /** {@code ItemBlockBase.addInformation}'s persistent branch, gate included. */
    public static void addInformation(ItemStack stack, @Nullable IPersistentInfoProvider provider,
            @Nullable Player player, List<Component> list, boolean ext) {
        if (provider != null && stack.hasTag()
                && stack.getTag().contains(IPersistentNBT.NBT_PERSISTENT_KEY)) {
            provider.addPersistentInformation(stack, persistentTag(stack), player, list, ext);
        }
    }

    /**
     * The shared tank line of the barrel family and the oil machines:
     * {@code <fill>/<max>mB <localized fluid>} in yellow, read from a scratch tank exactly
     * like the original {@code new FluidTank(Fluids.NONE, 0)} + {@code readFromNBT}.
     */
    public static Component tankLine(CompoundTag persistentTag, String prefix) {
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, 0);
        tank.readFromNBT(persistentTag, prefix);
        return Component.literal(tank.getFill() + "/" + tank.getMaxFill() + "mB ")
                .append(Component.translatable(tank.getTankType().getUnlocalizedName()))
                .withStyle(ChatFormatting.YELLOW);
    }

    /** One {@link #tankLine} per prefix, for the refinery/hydrotreater/reformer loops. */
    public static void addTankLines(List<Component> list, CompoundTag persistentTag, String... prefixes) {
        for (String prefix : prefixes) list.add(tankLine(persistentTag, prefix));
    }
}
