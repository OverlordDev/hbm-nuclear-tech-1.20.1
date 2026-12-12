package com.hbm.port.machine.fel;

import com.hbm.port.machine.silex.SilexRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemFELCrystal}: a stack-size-1 crystal that carries one
 * {@link FelWavelength}. The original five items are {@code laser_crystal_co2} (IR),
 * {@code laser_crystal_bismuth} (VISIBLE), {@code laser_crystal_cmb} (UV),
 * {@code laser_crystal_dnt} (GAMMA) and {@code laser_crystal_digamma} (DRX); there is no NULL
 * crystal, exactly like the original.
 *
 * <p>The tooltip is the original two lines: the description (the digamma crystal uses the
 * hardcoded obfuscated {@code THERADIANCEOFATHOUSANDSUNS} instead of its {@code .desc} key) and
 * the coloured wavelength name with its range.</p>
 */
public class ItemFelCrystal extends Item {
    private final FelWavelength wavelength;

    public ItemFelCrystal(Properties properties, FelWavelength wavelength) {
        super(properties);
        this.wavelength = wavelength;
    }

    public FelWavelength wavelength() {
        return this.wavelength;
    }

    /** The original five ids and their wavelengths, in {@code ModItems} declaration order. */
    public static List<String> ids() {
        return List.of("laser_crystal_co2", "laser_crystal_bismuth", "laser_crystal_cmb",
                "laser_crystal_dnt", "laser_crystal_digamma");
    }

    public static List<FelWavelength> wavelengths() {
        return List.of(FelWavelength.IR, FelWavelength.VISIBLE, FelWavelength.UV,
                FelWavelength.GAMMA, FelWavelength.DRX);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.is(SilexRegistration.LASER_CRYSTAL_DIGAMMA.get())) {
            tooltip.add(Component.literal("THERADIANCEOFATHOUSANDSUNS").withStyle(ChatFormatting.OBFUSCATED));
        } else {
            tooltip.add(Component.translatable(this.getDescriptionId(stack) + ".desc"));
        }
        tooltip.add(this.wavelength.displayName().copy().withStyle(this.wavelength.textColor)
                .append(Component.literal(" - ").withStyle(ChatFormatting.GRAY))
                .append(this.wavelength.range().copy().withStyle(this.wavelength.textColor)));
    }
}
