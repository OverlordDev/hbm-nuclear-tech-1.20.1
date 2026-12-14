package com.hbm.port.machine.autosawicf;

import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemICFPellet}. The item is metadata-free, so the two fuel
 * types live in the original NBT keys {@code type1}, {@code type2} and {@code muon}; the depletion
 * counter keeps the key {@code depletion} and the same 50,000,000,000 TU base divided by both
 * depletion speeds.
 *
 * <p>The original draws its background through a second render pass tinted by
 * {@code getColorFromItemStack}; the port uses a two-layer item model whose layer 0 is the same
 * background texture and registers the identical average-colour tint from
 * {@code AutosawIcfClientSetup}. The durability bar is the depletion percentage, as in the
 * original {@code showDurabilityBar}/{@code getDurabilityForDisplay}.</p>
 */
public class IcfPelletItem extends Item {
    public static final String NBT_TYPE_1 = "type1";
    public static final String NBT_TYPE_2 = "type2";
    public static final String NBT_MUON = "muon";
    public static final String NBT_DEPLETION = "depletion";
    public static final long MAX_DEPLETION_BASE = 50_000_000_000L;
    public static final long FUSING_BASE = 10_000_000L;

    public IcfPelletItem(Properties properties) { super(properties); }

    /** {@code ItemICFPellet.setup(EnumICFFuel, EnumICFFuel, boolean)}. */
    public static ItemStack setup(IcfFuel type1, IcfFuel type2, boolean muon) {
        return setup(new ItemStack(AutosawIcfRegistration.ICF_PELLET.get()), type1, type2, muon);
    }

    /** {@code ItemICFPellet.setup(ItemStack, ...)}: writes the three original NBT keys. */
    public static ItemStack setup(ItemStack stack, IcfFuel type1, IcfFuel type2, boolean muon) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putByte(NBT_TYPE_1, (byte) type1.ordinal());
        tag.putByte(NBT_TYPE_2, (byte) type2.ordinal());
        tag.putBoolean(NBT_MUON, muon);
        return stack;
    }

    /** {@code ItemICFPellet.getType}: an untagged pellet is deuterium/tritium, ordinals are clamped. */
    public static IcfFuel getType(ItemStack stack, boolean first) {
        if (!stack.hasTag()) return first ? IcfFuel.DEUTERIUM : IcfFuel.TRITIUM;
        int ordinal = stack.getTag().getByte(first ? NBT_TYPE_1 : NBT_TYPE_2);
        if (ordinal < 0 || ordinal >= IcfFuel.values().length) ordinal = first ? IcfFuel.DEUTERIUM.ordinal() : IcfFuel.TRITIUM.ordinal();
        return IcfFuel.values()[ordinal];
    }

    public static boolean isMuonCatalyzed(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(NBT_MUON);
    }

    /** {@code ItemICFPellet.getMaxDepletion}. */
    public static long getMaxDepletion(ItemStack stack) {
        long base = MAX_DEPLETION_BASE;
        base /= getType(stack, true).depletionSpeed;
        base /= getType(stack, false).depletionSpeed;
        return base;
    }

    /** {@code ItemICFPellet.getFusingDifficulty}: a muon pellet needs a quarter of the heat. */
    public static long getFusingDifficulty(ItemStack stack) {
        long base = FUSING_BASE;
        base *= getType(stack, true).fusingDifficulty * getType(stack, false).fusingDifficulty;
        if (isMuonCatalyzed(stack)) base /= 4;
        return base;
    }

    /** {@code ItemICFPellet.getDepletion}. */
    public static long getDepletion(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getLong(NBT_DEPLETION) : 0L;
    }

    /** {@code ItemICFPellet.react}: adds the heat to the depletion and returns the released heat. */
    public static long react(ItemStack stack, long heat) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putLong(NBT_DEPLETION, tag.getLong(NBT_DEPLETION) + heat);
        return (long) (heat * getType(stack, true).reactionMult * getType(stack, false).reactionMult);
    }

    /** {@code ItemICFPellet.getDurabilityForDisplay}. */
    public static double depletionRatio(ItemStack stack) {
        return (double) getDepletion(stack) / (double) getMaxDepletion(stack);
    }

    /** {@code getColorFromItemStack(pass 0)}: the average of both fuel colours. */
    public static int fuelColor(ItemStack stack) {
        IcfFuel type1 = getType(stack, true);
        IcfFuel type2 = getType(stack, false);
        int r = (((type1.color & 0xff0000) >> 16) + ((type2.color & 0xff0000) >> 16)) / 2;
        int g = (((type1.color & 0x00ff00) >> 8) + ((type2.color & 0x00ff00) >> 8)) / 2;
        int b = ((type1.color & 0x0000ff) + (type2.color & 0x0000ff)) / 2;
        return r << 16 | g << 8 | b;
    }

    /** {@code getSubItems}: the five pellets of the creative tab. */
    public static List<ItemStack> creativePellets() {
        return List.of(
                setup(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false),
                setup(IcfFuel.HELIUM3, IcfFuel.HELIUM4, false),
                setup(IcfFuel.LITHIUM, IcfFuel.OXYGEN, false),
                setup(IcfFuel.SODIUM, IcfFuel.CHLORINE, true),
                setup(IcfFuel.BERYLLIUM, IcfFuel.CALCIUM, true));
    }

    @Override public boolean isBarVisible(ItemStack stack) { return depletionRatio(stack) > 0D; }

    @Override public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13D * Math.max(0D, 1D - depletionRatio(stack)));
    }

    @Override public int getBarColor(ItemStack stack) { return 0x00FF00; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean muon = isMuonCatalyzed(stack);
        tooltip.add(Component.literal(ChatFormatting.GREEN + "Depletion: "
                + String.format(Locale.US, "%.1f", depletionRatio(stack) * 100D) + "%"));
        tooltip.add(Component.literal(ChatFormatting.YELLOW + "Fuel: "
                + Component.translatable("icffuel." + getType(stack, true).name().toLowerCase(Locale.US)).getString()
                + " / " + Component.translatable("icffuel." + getType(stack, false).name().toLowerCase(Locale.US)).getString()));
        tooltip.add(Component.literal(ChatFormatting.YELLOW + "Heat required: " + BatteryFormat.shortNumber(getFusingDifficulty(stack)) + "TU"));
        tooltip.add(Component.literal(ChatFormatting.YELLOW + "Reactivity multiplier: x"
                + (int) (getType(stack, true).reactionMult * getType(stack, false).reactionMult * 100) / 100D));
        if (muon) tooltip.add(Component.literal(ChatFormatting.DARK_AQUA + "Muon catalyzed!"));
    }
}
