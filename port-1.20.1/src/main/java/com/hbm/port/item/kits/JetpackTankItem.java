package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of the {@code jetpack_tank} branch of {@code ItemSyringe}: a stack-16 reserve fuel
 * syringe that fills the worn jetpack with up to 1000 mB of kerosene, plays
 * {@code item.jetpackTank} and is consumed only when at least some fuel fit.
 */
public class JetpackTankItem extends Item {
    public JetpackTankItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) return InteractionResultHolder.pass(stack);

        ItemStack jetpack = chest;
        ItemStack armor = null;
        if (ArmorModHandler.hasMods(chest)) {
            ItemStack mod = ArmorModHandler.pryMod(chest, ArmorModHandler.plate_only);
            if (mod != null) {
                jetpack = mod;
                armor = chest;
            }
        }
        if (jetpack == null || !(jetpack.getItem() instanceof FueledJetpack fillable)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!fillable.acceptsFluid(HbmFluids.KEROSENE, jetpack)) {
            return InteractionResultHolder.pass(stack);
        }
        int remaining = fillable.tryFill(HbmFluids.KEROSENE, 1000, jetpack);
        if (remaining < 1000) {
            HbmSounds.playAt(player, "item.jetpackTank", 1.0F, 1.0F);
            stack.shrink(1);
            if (armor != null) ArmorModHandler.applyMod(armor, jetpack);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Fills worn jetpack with up to 1000mB of kerosene"));
    }
}
