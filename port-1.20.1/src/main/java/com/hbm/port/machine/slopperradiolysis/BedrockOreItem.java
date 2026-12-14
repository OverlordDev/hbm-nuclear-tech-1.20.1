package com.hbm.port.machine.slopperradiolysis;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.special.ItemBedrockOreNew} restricted to the grade the ore slopper
 * produces, {@code BedrockOreGrade.BASE}. The original item used metadata
 * {@code grade.ordinal() << 4 | type.ordinal()}; 1.20.1 has no item metadata, so the same value is
 * stored in the stack tag {@value #TAG_VARIANT} together with a matching {@code CustomModelData}
 * value that selects the per-type model, exactly like {@code FusionComponentItem}. The name keeps
 * the original two-part translation: the grade key is formatted with the type key.
 *
 * <p>The twelve other grades belong to the bedrock ore processing chain (centrifuge, acidizer,
 * combination oven) and are not produced or registered by this slice; their metadata values keep
 * the original numbering so a later slice can add them without renumbering BASE.</p>
 */
public class BedrockOreItem extends Item {
    public static final String TAG_VARIANT = "BedrockOreVariant";

    public BedrockOreItem(Properties properties) {
        super(properties);
    }

    /** {@code ItemBedrockOreNew.make(BedrockOreGrade.BASE, type)}. */
    public static ItemStack make(BedrockOreType type) {
        return make(type, 1);
    }

    public static ItemStack make(BedrockOreType type, int count) {
        ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE.get(), count);
        int meta = type.baseMeta();
        if (meta != 0) {
            stack.getOrCreateTag().putInt(TAG_VARIANT, meta);
            stack.getOrCreateTag().putInt("CustomModelData", meta);
        }
        return stack;
    }

    /** Original metadata value, 0 when the stack was created without a variant tag. */
    public static int meta(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(TAG_VARIANT) : 0;
    }

    public static BedrockOreType type(ItemStack stack) {
        return BedrockOreType.fromMeta(meta(stack));
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return "item.bedrock_ore.type." + type(stack).suffix + ".name";
    }

    /** {@code getItemStackDisplayName}: {@code item.bedrock_ore.grade.base.name} around the type. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.bedrock_ore.grade.base.name",
                Component.translatable(this.getDescriptionId(stack))).withStyle(ChatFormatting.RESET);
    }
}
