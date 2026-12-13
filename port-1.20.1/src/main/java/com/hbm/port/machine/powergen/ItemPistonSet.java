package com.hbm.port.machine.powergen;

import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemPistons}: the combustion engine's piston sets.
 *
 * <p>The original registers one item ({@code piston_set}) with four metadata values; the port
 * registers one item per value, following the circuit item convention, so the ids are
 * {@code piston_set_steel}, {@code piston_set_dura}, {@code piston_set_desh} and
 * {@code piston_set_starmetal}. The efficiency table is the original
 * {@code EnumPistonType} table, indexed by {@link FuelGrade#ordinal()}:</p>
 *
 * <pre>
 * STEEL     1.00 0.75 0.25 0.00 0.00
 * DURA      0.50 1.00 0.90 0.50 0.00
 * DESH      0.00 0.50 1.00 0.75 0.00
 * STARMETAL 0.50 0.75 1.00 0.90 0.50
 * </pre>
 *
 * <p>The original stack size is 1 and the tooltip lists all five grades with their percentages,
 * which the port keeps with the original English grade labels.</p>
 */
public class ItemPistonSet extends Item {
    /** {@code EnumPistonType}, original declaration order. */
    public enum PistonType {
        STEEL(1.00D, 0.75D, 0.25D, 0.00D, 0.00D),
        DURA(0.50D, 1.00D, 0.90D, 0.50D, 0.00D),
        DESH(0.00D, 0.50D, 1.00D, 0.75D, 0.00D),
        STARMETAL(0.50D, 0.75D, 1.00D, 0.90D, 0.50D);

        private final double[] eff;

        PistonType(double... eff) {
            this.eff = new double[Math.min(FuelGrade.values().length, eff.length)];
            System.arraycopy(eff, 0, this.eff, 0, this.eff.length);
        }

        /** {@code type.eff[grade.ordinal()]}; grades past the table are 0. */
        public double efficiency(FuelGrade grade) {
            return grade != null && grade.ordinal() < this.eff.length ? this.eff[grade.ordinal()] : 0.0D;
        }

        public double[] efficiencies() {
            return this.eff.clone();
        }
    }

    private static final String[] GRADE_LABELS = {"Low", "Medium", "High", "Aviation", "Gaseous"};

    private final PistonType type;

    public ItemPistonSet(Properties properties, PistonType type) {
        super(properties);
        this.type = type;
    }

    public PistonType type() {
        return this.type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Fuel efficiency:").withStyle(ChatFormatting.YELLOW));
        for (FuelGrade grade : FuelGrade.values()) {
            tooltip.add(Component.literal("-" + GRADE_LABELS[grade.ordinal()] + ": "
                    + (int) (this.type.efficiency(grade) * 100.0D) + "%").withStyle(ChatFormatting.YELLOW));
        }
    }
}
