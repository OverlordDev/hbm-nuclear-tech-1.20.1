package com.hbm.port.item.loot2;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemAmmoContainer}: stack size 1; right click scans the
 * main inventory for Sedna guns with a default ammo, shuffles them, and for up to three of
 * them adds one default ammo stack (halved and rounded up for the makeshift meta-1 variant,
 * which also skips the one expensive default, {@code setDefaultAmmoExpensive} = gun_fatman).
 * The original metadata item is flattened like other port subtypes: meta 0 is
 * {@code ammo_container} (texture {@code ammo_container}), meta 1 is
 * {@code ammo_container_alt} (texture {@code ammo_container_alt}). The original 1.7.10
 * default ammo lives on every {@code ItemGunBaseNT}; in the port {@link ItemGunStandard} is the
 * class that carries {@code defaultAmmo}/{@code defaultAmmoAmount}. Sound is the original
 * {@code item.unpack}.
 */
public class AmmoContainerItem extends Item {
    private final boolean makeshift;

    public AmmoContainerItem(boolean makeshift) {
        super(new Item.Properties().stacksTo(1));
        this.makeshift = makeshift;
    }

    public boolean makeshift() {
        return this.makeshift;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        List<ItemStack> guns = new ArrayList<>();
        for (ItemStack inv : player.getInventory().items) {
            if (inv.isEmpty()) continue;
            if (!(inv.getItem() instanceof ItemGunStandard gun) || gun.defaultAmmo == null) continue;
            if (this.makeshift && isExpensiveDefault(inv)) continue;
            guns.add(inv);
        }
        if (guns.isEmpty()) return InteractionResultHolder.success(stack);

        Collections.shuffle(guns);
        int maxGunCount = 3;
        for (int i = 0; i < maxGunCount && i < guns.size(); i++) {
            ItemStack gunStack = guns.get(i);
            ItemGunStandard gun = (ItemGunStandard) gunStack.getItem();
            BulletConfig bullet = gun.defaultAmmo;
            Item ammoItem = bullet.getAmmoItem();
            if (ammoItem == null) continue;
            int count = gun.defaultAmmoAmount;
            if (this.makeshift) count = (int) Math.ceil(count / 2D);
            ItemStack ammo = new ItemStack(ammoItem, count);
            if (!player.getInventory().add(ammo)) player.drop(ammo, false);
        }
        HbmSounds.playAt(player, "item.unpack", 1.0F, 1.0F);
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    /** Only {@code gun_fatman} used {@code setDefaultAmmoExpensive} in the original. */
    private static boolean isExpensiveDefault(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.getPath().equals("gun_fatman");
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = this.makeshift ? "item.hbm.ammo_container_alt.desc" : "item.hbm.ammo_container.desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
