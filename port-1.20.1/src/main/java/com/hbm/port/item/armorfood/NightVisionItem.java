package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemModNightVision} ({@code night_vision}): helmet-only mod. While the piece
 * and the full powered electric set are worn, the original server tick granted Night Vision
 * for 300 ticks, marked the armor NBT with {@code ITEM_MOD_NV_ACTIVE} and wore the armor by one
 * point with a 1-in-200 chance; both are ported. The original {@code enableHUD} check is the
 * default-on player HUD toggle, which has no port keybind, so night vision is always enabled;
 * the disable branch is identical to the original when the HUD flag is on.
 */
public class NightVisionItem extends ArmorModItem {
    public static final String ACTIVE_TAG = "ITEM_MOD_NV_ACTIVE";

    public NightVisionItem() {
        super(ArmorModHandler.helmet_only, true, false, false, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.hbm.night_vision.description.item")
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.translatable("item.hbm.night_vision.description.in_armor", stack.getHoverName())
                .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;
        if (!(armor.getItem() instanceof PoweredArmorItem)) return;
        if (PoweredArmorHandler.wornSet(player) == null) return;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15 * 20, 0));
        if (armor.getTag() == null || !armor.getTag().contains(ACTIVE_TAG)) {
            armor.getOrCreateTag().putBoolean(ACTIVE_TAG, true);
        }
        if (player.getRandom().nextInt(200) == 0) armor.hurtAndBreak(1, player, broken -> { });
    }
}
