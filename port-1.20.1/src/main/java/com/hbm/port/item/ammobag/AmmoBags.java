package com.hbm.port.item.ammobag;

import com.hbm.port.weapon.BulletConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Shared logic of the ammo bags and the casing bag, used by the item classes and the magazines. */
public final class AmmoBags {
    public static final int AMMO_SIZE = 8;
    public static final int CASING_SIZE = 15;

    private AmmoBags() { }

    public static boolean isAmmoBag(ItemStack stack) {
        return stack.getItem() instanceof AmmoBagItem;
    }

    public static boolean isInfinite(ItemStack stack) {
        return stack.getItem() instanceof AmmoBagItem bag && bag.infinite;
    }

    /** A view of the ammo bag's eight slots (they take plain rounds only, see {@link AmmoBagItem#accepts}). */
    public static BagInventory ammo(ItemStack bag) {
        return new BagInventory(bag, AMMO_SIZE, AmmoBagItem::accepts);
    }

    /** {@code IMagazine.handleAmmoBag}: the first casing bag in the main inventory collects half of the spent casings. */
    public static void handleCasings(Inventory inventory, BulletConfig config, int shotsFired) {
        if (inventory == null || config == null || shotsFired <= 0) return;
        Item ammo = config.getAmmoItem();
        if (ammo == null) return;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(ammo);
        CasingMap.Casing casing = CasingMap.of(key.getPath());
        if (casing == null || casing.amount() <= 0) return;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(key.getNamespace(), casing.itemId()));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return;
        for (ItemStack stack : inventory.items) {
            if (stack.getItem() instanceof CasingBagItem
                    && pushCasing(stack, new ItemStack(item), 1F / casing.amount() * 0.5F * shotsFired)) return;
        }
    }

    /**
     * {@code ItemCasingBag.pushCasing}: adds {@code amount} of a casing to the bag's per-type progress; whenever the
     * progress reaches one, a casing item is stored. Returns true when the casing was taken (the progress only
     * advances while the previous value stayed below one, which is how a full bag stops absorbing).
     */
    public static boolean pushCasing(ItemStack bag, ItemStack casing, float amount) {
        CompoundTag tag = bag.getOrCreateTag();
        String name = BuiltInRegistries.ITEM.getKey(casing.getItem()).toString();
        boolean taken = false;
        if (tag.getFloat(name) < 1) {
            taken = true;
            tag.putFloat(name, tag.getFloat(name) + amount);
        }
        if (tag.getFloat(name) >= 1) {
            BagInventory inv = new BagInventory(bag, CASING_SIZE, stack -> false);
            ItemStack toAdd = casing.copy();
            while (tag.getFloat(name) >= 1) {
                boolean didSomething = false;
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    if (toAdd.isEmpty()) break;
                    ItemStack slot = inv.getItem(i);
                    if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, toAdd)) {
                        int room = Math.min(toAdd.getCount(), slot.getMaxStackSize() - slot.getCount());
                        toAdd.shrink(room);
                        slot.grow(room);
                        if (room > 0) didSomething = true;
                    }
                }
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    if (toAdd.isEmpty()) break;
                    if (inv.getItem(i).isEmpty()) {
                        inv.slots[i] = toAdd;
                        didSomething = true;
                        break;
                    }
                }
                if (didSomething) {
                    tag.putFloat(name, tag.getFloat(name) - 1F);
                    taken = true;
                    toAdd = casing.copy();
                } else {
                    break;
                }
            }
            inv.setChanged();
        }
        return taken;
    }
}
