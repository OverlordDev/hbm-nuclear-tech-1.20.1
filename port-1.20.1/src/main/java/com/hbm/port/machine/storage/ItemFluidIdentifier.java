package com.hbm.port.machine.storage;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemFluidIDMulti}: a universal fluid identifier that stores a primary and a
 * secondary {@link HbmFluid} in the item NBT under the original {@code fluid1}/{@code fluid2} keys.
 *
 * <p>The original selects fluids in {@code GUIScreenFluid}; that screen is out of scope here.
 * The primary/secondary behaviour is kept: a plain right click in the air swaps both types and
 * plays {@code random.orb}, while shift right click in the air advances the primary type through
 * the registered fluids (the documented stand-in for the original selection GUI). Clicking a
 * barrel with the item while sneaking sets the barrel's tank type, as
 * {@code BlockFluidBarrel.onBlockActivated} does.</p>
 */
public class ItemFluidIdentifier extends Item {
    public static final String NBT_PRIMARY = "fluid1";
    public static final String NBT_SECONDARY = "fluid2";

    public ItemFluidIdentifier(Properties properties) { super(properties); }

    public static HbmFluid getPrimary(ItemStack stack) { return read(stack, NBT_PRIMARY); }

    public static HbmFluid getSecondary(ItemStack stack) { return read(stack, NBT_SECONDARY); }

    public static void setPrimary(ItemStack stack, HbmFluid fluid) { stack.getOrCreateTag().putInt(NBT_PRIMARY, fluid.getId()); }

    public static void setSecondary(ItemStack stack, HbmFluid fluid) { stack.getOrCreateTag().putInt(NBT_SECONDARY, fluid.getId()); }

    private static HbmFluid read(ItemStack stack, String key) {
        return stack.hasTag() && stack.getTag().contains(key) ? HbmFluids.fromId(stack.getTag().getInt(key)) : HbmFluids.NONE;
    }

    /** {@code ItemFluidIDMulti.getSubItems}: one stack per selectable fluid as primary. */
    public static ItemStack create(HbmFluid primary, HbmFluid secondary) {
        ItemStack stack = new ItemStack(BarrelRegistration.FLUID_IDENTIFIER.get());
        setPrimary(stack, primary);
        setSecondary(stack, secondary);
        return stack;
    }

    /** {@code ItemFluidIDMulti.onItemRightClick}: swap primary/secondary, or advance the primary. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        if (player.isShiftKeyDown()) {
            HbmFluid next = nextPrimary(getPrimary(stack));
            setPrimary(stack, next);
            player.displayClientMessage(Component.literal("Primary: " + next.getName()), true);
            return InteractionResultHolder.consume(stack);
        }

        HbmFluid primary = getPrimary(stack);
        HbmFluid secondary = getSecondary(stack);
        setPrimary(stack, secondary);
        setSecondary(stack, primary);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.25F, 1.25F);
        player.displayClientMessage(Component.literal("Primary: " + secondary.getName()), true);
        return InteractionResultHolder.consume(stack);
    }

    private static HbmFluid nextPrimary(HbmFluid current) {
        List<HbmFluid> fluids = HbmFluids.all();
        int start = Math.max(fluids.indexOf(current), 0);
        for (int i = 1; i <= fluids.size(); i++) {
            HbmFluid candidate = fluids.get((start + i) % fluids.size());
            if (!candidate.isNone()) return candidate;
        }
        return HbmFluids.NONE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Primary: " + getPrimary(stack).getName()).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Secondary: " + getSecondary(stack).getName()).withStyle(ChatFormatting.GRAY));
    }
}
