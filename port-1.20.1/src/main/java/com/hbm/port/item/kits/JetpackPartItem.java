package com.hbm.port.item.kits;

import com.hbm.port.armor.ArmorModHandler;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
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
 * Port of {@code com.hbm.items.armor.jetpack.JetpackPart}: the nine {@code EnumJetpackPart}
 * install/swap items, flattened to {@code jetpack_part_<enum>} ids. Right-clicking with a part
 * installs it on the modular jetpack worn as the chestplate's {@code plate_only} armor mod, ejects
 * a replaced part to the inventory (or drops it), clears fuel when a tank is swapped, and rejects
 * an extension tank when no tank is installed.
 */
public class JetpackPartItem extends Item {
    private final JetpackPartType part;

    public JetpackPartItem(JetpackPartType part) {
        super(new Item.Properties().stacksTo(1));
        this.part = part;
    }

    public JetpackPartType part() { return this.part; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        ItemStack armor = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack jetpack = findWornJetpack(player);
        if (jetpack == null) return InteractionResultHolder.pass(stack);

        if (ModularJetpackItem.isPartInstalled(jetpack, this.part)) {
            return InteractionResultHolder.pass(stack);
        }

        if (this.part.tankFluid != null) {
            JetpackPartType existing = ModularJetpackItem.getInstalledTank(jetpack);
            ((ModularJetpackItem) jetpack.getItem()).setFuel(jetpack, 0);
            ejectAndReplace(player, jetpack, existing, this.part);
            stack.shrink(1);
        } else if (this.part == JetpackPartType.STABILIZER || this.part.isWings()) {
            JetpackPartType existing = ModularJetpackItem.getInstalledFlightModel(jetpack);
            ejectAndReplace(player, jetpack, existing, this.part);
            stack.shrink(1);
        } else if (this.part.velocity > 0D) {
            JetpackPartType existing = ModularJetpackItem.getInstalledThruster(jetpack);
            ejectAndReplace(player, jetpack, existing, this.part);
            stack.shrink(1);
        } else if (this.part == JetpackPartType.EXTENSION_TANKS
                && ModularJetpackItem.getInstalledTank(jetpack) == null) {
            return InteractionResultHolder.pass(stack);
        } else {
            ModularJetpackItem.togglePart(jetpack, this.part, true);
            stack.shrink(1);
        }
        if (!armor.isEmpty() && ArmorModHandler.hasMods(armor)) {
            ArmorModHandler.applyMod(armor, jetpack);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Nullable
    private static ItemStack findWornJetpack(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) return null;
        if (chest.getItem() instanceof ModularJetpackItem) return chest;
        if (ArmorModHandler.hasMods(chest)) {
            ItemStack mod = ArmorModHandler.pryMod(chest, ArmorModHandler.plate_only);
            if (mod != null && mod.getItem() instanceof ModularJetpackItem) return mod;
        }
        return null;
    }

    private static void ejectAndReplace(Player player, ItemStack jetpack, @Nullable JetpackPartType existing,
            JetpackPartType replacement) {
        if (existing != null) {
            ejectPart(player, existing);
            ModularJetpackItem.togglePart(jetpack, existing, false);
        }
        ModularJetpackItem.togglePart(jetpack, replacement, true);
    }

    /** {@code JetpackPart.ejectPart}. */
    public static void ejectPart(Player player, JetpackPartType part) {
        if (player.getAbilities().instabuild) return;
        ItemStack stack = new ItemStack(KitRegistration.item(part.id));
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.part.descKey()).withStyle(ChatFormatting.YELLOW));
    }
}
