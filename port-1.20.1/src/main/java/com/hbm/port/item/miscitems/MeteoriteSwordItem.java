package com.hbm.port.item.miscitems;

import com.hbm.port.material.tool.HbmSwordItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemSwordMeteorite}: twelve swords sharing the {@code meteorite_sword} sprite,
 * repair item {@code plate_paa}, harvest level 4, 0 uses, speed 50 and enchantability 200, with
 * the original total attack values 9 through 75 (the port's sword modifier is total - 1) and
 * italic two-line {@code <item>.desc} tooltip split on {@code $}. Original
 * {@code setMaxDamage(0)} keeps them unbreakable and stack size one.
 */
public class MeteoriteSwordItem extends HbmSwordItem {
    public static final String[] NAMES = {
            "meteorite_sword", "meteorite_sword_seared", "meteorite_sword_reforged",
            "meteorite_sword_hardened", "meteorite_sword_alloyed", "meteorite_sword_machined",
            "meteorite_sword_treated", "meteorite_sword_etched", "meteorite_sword_bred",
            "meteorite_sword_irradiated", "meteorite_sword_fused", "meteorite_sword_baleful"};
    public static final float[] ATTACK_DAMAGE = {9F, 10F, 12.5F, 15F, 17.5F, 20F, 22.5F, 25F, 30F, 35F, 50F, 75F};
    public static final int USES = 0;
    public static final float SPEED = 50F;
    public static final int ENCHANTMENT_VALUE = 200;
    public static final int HARVEST_LEVEL = 4;

    private static final Tier METEORITE_TIER = new Tier() {
        @Override public int getUses() { return USES; }
        @Override public float getSpeed() { return SPEED; }
        @Override public float getAttackDamageBonus() { return 0F; }
        @Override public int getLevel() { return HARVEST_LEVEL; }
        @Override public int getEnchantmentValue() { return ENCHANTMENT_VALUE; }
        @Override
        public Ingredient getRepairIngredient() {
            Item plate = com.hbm.port.material.hazmat.HazmatRegistration.item("plate_paa");
            return plate == null ? Ingredient.EMPTY : Ingredient.of(plate);
        }
    };

    private final float totalDamage;

    public MeteoriteSwordItem(float totalDamage) {
        super(METEORITE_TIER, totalDamage - 1F, -2.4F, new Item.Properties().stacksTo(1));
        this.totalDamage = totalDamage;
    }

    public float totalDamage() { return totalDamage; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        String key = this.getDescriptionId() + ".desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.ITALIC));
        }
    }
}
