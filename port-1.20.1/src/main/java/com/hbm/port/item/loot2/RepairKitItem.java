package com.hbm.port.item.loot2;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemRepairKit}: stack size 1, max damage {@code dura - 1}
 * (the original constructor's {@code setMaxDamage(dura - 1)}: 9 for {@code gun_kit_1(10)},
 * 99 for {@code gun_kit_2(100)}). Right click on the server scans hotbar slots 0..8, reduces
 * every config of every held gun by a quarter of its max durability (floor zero), and if any
 * condition was restored plays {@code item.spray} / {@code item.repair} and spends one point
 * of the kit's durability. Original 1.7.10 durability semantics match 1.20.1's max damage.
 */
public class RepairKitItem extends Item {
    private final String soundKey;

    public RepairKitItem(int maxDamage, String soundKey) {
        super(new Item.Properties().stacksTo(1).durability(maxDamage));
        this.soundKey = soundKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);

        boolean didSomething = false;
        for (int i = 0; i < 9 && i < player.getInventory().items.size(); i++) {
            ItemStack item = player.getInventory().items.get(i);
            if (item.isEmpty() || !(item.getItem() instanceof ItemGunBase gun)) continue;
            int configs = gun.getConfigCount();
            for (int j = 0; j < configs; j++) {
                GunConfig cfg = gun.getConfig(item, j);
                float maxDura = cfg.getDurability(item);
                float wear = Math.min(ItemGunBase.getWear(item, j), maxDura);
                if (wear > 0F) {
                    ItemGunBase.setWear(item, j, Math.max(0F, ItemGunBase.getWear(item, j) - maxDura * 0.25F));
                    didSomething = true;
                }
            }
        }

        if (didSomething) {
            HbmSounds.playAt(player, this.soundKey, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
            }
        }
        return InteractionResultHolder.success(stack);
    }
}
