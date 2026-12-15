package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.machine.bedrock.BedrockRegistration;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemBedrockOreNew}: all 26 grades x 6 types. The
 * original item used metadata {@code grade.ordinal() << 4 | type.ordinal()}; 1.20.1 has no
 * item metadata, so the same value is stored in the stack tag {@value #TAG_VARIANT} together
 * with a matching {@code CustomModelData} value that selects the per-variant model, exactly
 * like {@code FusionComponentItem}. The tag is written for every variant, including meta 0.
 * The name keeps the original two-part translation: the grade key is formatted with the type
 * key, and the tooltip lists the grade's processing traits.
 */
public class BedrockOreItem extends Item {
    public static final String TAG_VARIANT = "BedrockOreVariant";

    /** {@code MaterialShapes.FRAGMENT.q(1)}: one fragment is eight quanta of its material. */
    public static final int FRAGMENT_QUANTUM = 8;

    public BedrockOreItem(Properties properties) {
        super(properties);
    }

    /** {@code ItemBedrockOreNew.make(BedrockOreGrade.BASE, type)}. */
    public static ItemStack make(BedrockOreType type) {
        return make(BedrockOreGrade.BASE, type, 1);
    }

    public static ItemStack make(BedrockOreType type, int count) {
        return make(BedrockOreGrade.BASE, type, count);
    }

    /** {@code ItemBedrockOreNew.make(grade, type)}. */
    public static ItemStack make(BedrockOreGrade grade, BedrockOreType type) {
        return make(grade, type, 1);
    }

    public static ItemStack make(BedrockOreGrade grade, BedrockOreType type, int count) {
        ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE.get(), count);
        int meta = type.meta(grade);
        stack.getOrCreateTag().putInt(TAG_VARIANT, meta);
        stack.getOrCreateTag().putInt("CustomModelData", meta);
        return stack;
    }

    /** Original metadata value, 0 when the stack was created without a variant tag. */
    public static int meta(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(TAG_VARIANT) : 0;
    }

    public static BedrockOreGrade grade(ItemStack stack) {
        return BedrockOreGrade.fromMeta(meta(stack));
    }

    public static BedrockOreType type(ItemStack stack) {
        return BedrockOreType.fromMeta(meta(stack));
    }

    /** {@code ItemBedrockOreNew.extract}: a fragment stack, capped at 64 like the original. */
    public static ItemStack extract(BedrockOreOutput output, double amount) {
        int count = Math.min((int) Math.ceil(output.amount() * amount), 64);
        return new ItemStack(BedrockRegistration.fragment(output.material()), count);
    }

    /**
     * {@code ItemBedrockOreNew.toFluid}: the molten form of a smeltable output, or {@code null}
     * when the material is not smeltable (the arc furnace drops those outputs).
     */
    @Nullable
    public static MoltenStack toFluid(BedrockOreOutput output, double amount) {
        if (!output.material().smeltable) return null;
        var material = MoltenMaterials.byName(output.material().name);
        if (material == null) return null;
        return new MoltenStack(material, (int) Math.ceil(FRAGMENT_QUANTUM * output.amount() * amount));
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return "item.bedrock_ore.type." + type(stack).suffix + ".name";
    }

    /** {@code getItemStackDisplayName}: the grade key formatted with the type key. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(grade(stack).translationKey(),
                Component.translatable(this.getDescriptionId(stack))).withStyle(ChatFormatting.RESET);
    }

    /** {@code addInformation}: one line per processing trait of the grade. */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (BedrockOreGrade.ProcessingTrait trait : grade(stack).traits) {
            tooltip.add(Component.translatable("item.bedrock_ore.trait." + trait.name().toLowerCase(Locale.US)));
        }
    }
}
