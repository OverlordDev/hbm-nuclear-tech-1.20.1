package com.hbm.port.item.miscitems;

import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.entity.fx.FxEntityRegistration;
import com.hbm.port.entity.fx.QuasarEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemDigamma(60)}: 64 per stack, returns {@code particle_empty} when crafted,
 * accumulates 1/60 digamma per inventory tick and, once dropped and grounded, spawns the 5F
 * {@code EntityQuasar} black hole and vanishes. The original {@code WeaponConfig.dropSing}
 * switch defaults to on; the port has no such config and keeps the default.
 */
public class DigammaParticleItem extends Item {
    public static final int HALFLIFE_TICKS = 60;

    public DigammaParticleItem() {
        super(new Item.Properties().stacksTo(64));
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) { return true; }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack itemStack) {
        Item empty = MiscItemsRegistration.existing("particle_empty");
        return empty == null ? ItemStack.EMPTY : new ItemStack(empty);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof Player player) {
            Digamma.applyData(player, 1F / HALFLIFE_TICKS);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity == null || entity.level().isClientSide) return false;
        if (!entity.onGround()) return false;
        // Original ItemDigamma: a grounded particle spawns EntityQuasar(world, 5F) and is consumed.
        QuasarEntity quasar = new QuasarEntity(FxEntityRegistration.QUASAR.get(), entity.level(), 5F);
        quasar.setPos(entity.getX(), entity.getY(), entity.getZ());
        entity.level().addFreshEntity(quasar);
        entity.discard();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("trait.hlParticle", "1.67*10³⁴a").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("trait.hlPlayer", (HALFLIFE_TICKS / 20F) + "s")
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("[").withStyle(ChatFormatting.RED)
                .append(Component.translatable("trait.digamma").withStyle(ChatFormatting.RED))
                .append(Component.literal("]").withStyle(ChatFormatting.RED)));
        float d = ((int) ((1000F / HALFLIFE_TICKS) * 200F)) / 10F;
        tooltip.add(Component.literal(d + "mDRX/s").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.literal("[").withStyle(ChatFormatting.RED)
                .append(Component.translatable("trait.drop").withStyle(ChatFormatting.RED))
                .append(Component.literal("]").withStyle(ChatFormatting.RED)));
    }
}
