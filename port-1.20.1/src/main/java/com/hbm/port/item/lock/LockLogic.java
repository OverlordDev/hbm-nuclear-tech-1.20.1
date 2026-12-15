package com.hbm.port.item.lock;

import com.hbm.port.machine.keyforgemisc.ItemKey;
import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code TileEntityLockableBase.canAccess} and its private {@code tryPick}.
 *
 * <p>An unlocked lock can always be accessed. A locked one opens for a held {@code ItemKey}
 * whose pins match, or for the {@code key_red} master key (both play
 * {@code hbm:block.lockOpen}); anything else falls through to pin-picking. Picking consumes
 * one {@code pin} either way: held pin plus any screwdriver in the inventory, or held
 * screwdriver plus a pin in the inventory. The success chance is
 * {@code lockMod * 100} percent, multiplied by 100 while wearing a {@code jackt} or
 * {@code jackt2} chest piece (the original {@code ArmorUtil.checkArmorPiece(player, item, 2)}
 * chest slot); success plays {@code hbm:item.pinUnlock}, failure {@code hbm:item.pinBreak}
 * at pitch {@code 0.8 + rand * 0.2}.</p>
 */
public final class LockLogic {
    private static final ResourceLocation KEY_RED = new ResourceLocation("hbm", "key_red");
    private static final ResourceLocation JACKT = new ResourceLocation("hbm", "jackt");
    private static final ResourceLocation JACKT2 = new ResourceLocation("hbm", "jackt2");

    private LockLogic() { }

    /** {@code TileEntityLockableBase.canAccess}. */
    public static boolean canAccess(ILockable lock, Player player) {
        if (!lock.isLocked()) return true;
        if (player == null) return false;

        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof ItemKey && ItemKeyPin.getPins(held) == lock.getPins()) {
            HbmSounds.playAt(player, "block.lockOpen", 1.0F, 1.0F);
            return true;
        }
        if (KEY_RED.equals(ForgeRegistries.ITEMS.getKey(held.getItem()))) {
            HbmSounds.playAt(player, "block.lockOpen", 1.0F, 1.0F);
            return true;
        }
        return tryPick(lock, player);
    }

    /** {@code TileEntityLockableBase.tryPick}. */
    public static boolean tryPick(ILockable lock, Player player) {
        boolean canPick = false;
        ItemStack held = player.getMainHandItem();
        double chanceOfSuccess = lock.getMod() * 100;

        if (held.is(LockItemsRegistration.PIN.get()) && hasScrewdriver(player)) {
            held.shrink(1);
            canPick = true;
        }
        if (SpecialToolType.getType(held) == SpecialToolType.SCREWDRIVER && consumePin(player)) {
            canPick = true;
        }

        if (canPick) {
            if (hasJacket(player)) chanceOfSuccess *= 100D;

            double rand = player.level().random.nextDouble() * 100;
            if (chanceOfSuccess > rand) {
                HbmSounds.playAt(player, "item.pinUnlock", 1.0F, 1.0F);
                return true;
            }
            HbmSounds.playAt(player, "item.pinBreak", 1.0F, 0.8F + player.level().random.nextFloat() * 0.2F);
        }
        return false;
    }

    private static boolean hasScrewdriver(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (SpecialToolType.getType(stack) == SpecialToolType.SCREWDRIVER) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (SpecialToolType.getType(stack) == SpecialToolType.SCREWDRIVER) return true;
        }
        return false;
    }

    /** {@code Inventory.consumeInventoryItem(ModItems.pin)} over the main inventory. */
    private static boolean consumePin(Player player) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!stack.is(LockItemsRegistration.PIN.get())) continue;
            stack.shrink(1);
            if (stack.isEmpty()) player.getInventory().items.set(i, ItemStack.EMPTY);
            return true;
        }
        return false;
    }

    /** {@code ArmorUtil.checkArmorPiece(player, ModItems.jackt, 2)} and the jackt2 twin. */
    private static boolean hasJacket(Player player) {
        ItemStack chest = player.getInventory().armor.get(2);
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(chest.getItem());
        return JACKT.equals(key) || JACKT2.equals(key);
    }
}
