package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemPancake(20, 20, false)}: food 20 with saturation modifier 20, always
 * edible. Eating requires the full lunar cybernetic (BJ) suit with the {@code bj_helmet}
 * equipped ({@code ArmorFSB.hasFSBArmorIgnoreCharge}), otherwise the original yellow
 * "Your teeth are too soft to eat this." chat line is sent; on eat every worn
 * {@code IBatteryItem} piece is recharged to its maximum. The four tooltip lines are original.
 */
public class PancakeItem extends Item {
    public PancakeItem() {
        super(new Item.Properties().stacksTo(64).food(new FoodProperties.Builder()
                .nutrition(20).saturationMod(20F).alwaysEat().build()));
    }

    private static boolean canEat(Player player) {
        if (PoweredArmorHandler.wornSetIgnoreCharge(player) == null) return false;
        Item helmet = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "bj_helmet"));
        return player.getItemBySlot(EquipmentSlot.HEAD).is(helmet);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canEat(player)) {
            if (!level.isClientSide) {
                player.sendSystemMessage(Component.literal(ChatFormatting.YELLOW
                        + "Your teeth are too soft to eat this."));
            }
            return InteractionResultHolder.pass(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof Player player && !level.isClientSide) {
            for (ItemStack armor : player.getArmorSlots()) {
                if (armor.getItem() instanceof IBatteryItem battery) {
                    battery.setCharge(armor, battery.getMaxCharge(armor));
                }
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Can be eaten to recharge lunar cybernetic armor"));
        lines.add(Component.literal("Not for people with weak molars"));
        lines.add(Component.literal(""));
        lines.add(Component.literal("Half burnt and smells horrible"));
    }
}
