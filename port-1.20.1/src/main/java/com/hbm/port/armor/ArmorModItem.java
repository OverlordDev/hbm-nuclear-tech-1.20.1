package com.hbm.port.armor;

import com.google.common.collect.Multimap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Port of {@code com.hbm.items.armor.ItemArmorMod}: a stack-to-one mod item with a fixed mod slot
 * and the armor types it applies to, plus the original hook surface the mod tick, tooltip and
 * render dispatchers call ({@link #modUpdate}, {@link #modDamage}, {@link #getModifiers},
 * {@link #addDesc}, {@link #modRender}). The 1.7.10 {@code RenderPlayerEvent.SetArmorModel} event
 * does not exist in 1.20.1, so {@link #modRender} takes {@code RenderPlayerEvent.Post} instead;
 * the M65 worn-mask body that used the old event is not ported (see {@link AttachmentMaskItem}).
 */
public class ArmorModItem extends Item {
    public final int type;
    public final boolean helmet;
    public final boolean chestplate;
    public final boolean leggings;
    public final boolean boots;

    public ArmorModItem(int type, boolean helmet, boolean chestplate, boolean leggings, boolean boots) {
        this(type, helmet, chestplate, leggings, boots, new Item.Properties().stacksTo(1));
    }

    /** Properties overload for armor mods with durability (the insert items). */
    public ArmorModItem(int type, boolean helmet, boolean chestplate, boolean leggings, boolean boots,
            Item.Properties properties) {
        super(properties);
        this.type = type;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }

    /** Original {@code addInformation}: applicable armor types, then the slot line. */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("armorMod.applicableTo").withStyle(ChatFormatting.DARK_PURPLE));
        if (helmet && chestplate && leggings && boots) {
            lines.add(Component.literal("  ").append(Component.translatable("armorMod.all")));
        } else {
            if (helmet) lines.add(Component.literal("  ").append(Component.translatable("armorMod.helmets")));
            if (chestplate) lines.add(Component.literal("  ").append(Component.translatable("armorMod.chestplates")));
            if (leggings) lines.add(Component.literal("  ").append(Component.translatable("armorMod.leggings")));
            if (boots) lines.add(Component.literal("  ").append(Component.translatable("armorMod.boots")));
        }
        lines.add(Component.literal("Slot:").withStyle(ChatFormatting.DARK_PURPLE));
        String slotKey = switch (type) {
            case ArmorModHandler.helmet_only -> "armormod.type.helmet";
            case ArmorModHandler.plate_only -> "armormod.type.chestplate";
            case ArmorModHandler.legs_only -> "armormod.type.leggings";
            case ArmorModHandler.boots_only -> "armormod.type.boots";
            case ArmorModHandler.servos -> "armormod.type.servo";
            case ArmorModHandler.cladding -> "armormod.type.cladding";
            case ArmorModHandler.kevlar -> "armormod.type.insert";
            case ArmorModHandler.extra -> "armormod.type.special";
            case ArmorModHandler.battery -> "armormod.type.battery";
            default -> null;
        };
        if (slotKey != null) lines.add(Component.literal("  ").append(Component.translatable(slotKey)));
    }

    /** Original default {@code addDesc}: the mod's own name on the armor piece tooltip. */
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(stack.getHoverName());
    }

    /** Original {@code modUpdate}: called every tick for each worn mod. */
    public void modUpdate(LivingEntity entity, ItemStack armor) { }

    /** Original {@code modDamage}: called on every LivingHurtEvent for each worn mod. */
    public void modDamage(LivingHurtEvent event, ItemStack armor) { }

    /**
     * Original {@code getModifiers}: attribute-name to modifier multimap applied while the piece
     * is worn, or {@code null} like the original default.
     */
    public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
        return null;
    }

    /** Original {@code modRender}, re-pointed at the 1.20.1 Post event; default is a no-op. */
    @OnlyIn(Dist.CLIENT)
    public void modRender(RenderPlayerEvent.Post event, ItemStack armor) { }
}
