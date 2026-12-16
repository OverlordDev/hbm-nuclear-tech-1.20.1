package com.hbm.port.api.upgrade;

import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.UpgradeManagerNT}, with the original caching and
 * stacking rules preserved exactly:
 *
 * <ol>
 *   <li>The owner must implement {@link IUpgradeInfoProvider}; otherwise the call is a
 *       no-op and any previously computed levels stay.</li>
 *   <li>The inclusive slot range {@code [start, end]} is copied; if it equals the cached
 *       copy nothing is recomputed.</li>
 *   <li>Otherwise the level map is cleared and rebuilt: an upgrade whose type is not a
 *       key of {@code getValidUpgrades()} is ignored; a non-mutex type adds its item
 *       {@code tier} and is capped at the machine's valid maximum for that type.</li>
 *   <li>A mutex type ({@code LM_SMELTER} etc.) does not stack at all: the first mutex
 *       type wins at level 1, a later mutex type only replaces it when its ordinal is
 *       strictly greater, and the valid maximum is not consulted.</li>
 * </ol>
 *
 * <p>Two original quirks are preserved deliberately. {@code mutexType} is never reset
 * when the map is cleared, so after a rescan the previously winning mutex type cannot
 * win again at the same ordinal. And if {@code getValidUpgrades()} returns {@code null}
 * mid-scan, the scan returns early with the partially rebuilt map (the cache has already
 * been updated, so the partial result sticks until the slots change).
 */
public class UpgradeManagerNT {

    public Object owner;
    public ItemStack[] cachedSlots;

    private UpgradeType mutexType;
    public Map<UpgradeType, Integer> upgrades = new HashMap<>();

    public UpgradeManagerNT(Object owner) { this.owner = owner; }

    @Deprecated public UpgradeManagerNT() { }

    public void checkSlots(List<ItemStack> slots, int start, int end) {
        checkSlotsInternal(owner, slots == null ? null : slots.toArray(new ItemStack[0]), start, end);
    }

    public void checkSlots(ItemStack[] slots, int start, int end) {
        checkSlotsInternal(owner, slots, start, end);
    }

    @Deprecated public void checkSlots(Object owner, List<ItemStack> slots, int start, int end) {
        checkSlotsInternal(owner, slots == null ? null : slots.toArray(new ItemStack[0]), start, end);
    }

    @Deprecated public void checkSlots(Object owner, ItemStack[] slots, int start, int end) {
        checkSlotsInternal(owner, slots, start, end);
    }

    private void checkSlotsInternal(Object te, ItemStack[] slots, int start, int end) {
        if (!(te instanceof IUpgradeInfoProvider) || slots == null)
            return;

        ItemStack[] upgradeSlots = Arrays.copyOfRange(slots, start, end + 1);

        if (Arrays.equals(upgradeSlots, cachedSlots))
            return;

        cachedSlots = upgradeSlots.clone();

        upgrades.clear();

        for (int i = 0; i <= end - start; i++) {
            if (upgradeSlots[i] != null && upgradeSlots[i].getItem() instanceof MachineUpgradeItem) {
                MachineUpgradeItem item = (MachineUpgradeItem) upgradeSlots[i].getItem();
                IUpgradeInfoProvider upgradable = (IUpgradeInfoProvider) te;

                if (upgradable.getValidUpgrades() == null)
                    return;

                if (upgradable.getValidUpgrades().containsKey(item.type())) {
                    if (item.type().mutex()) {
                        if (mutexType == null) {
                            upgrades.put(item.type(), 1);
                            mutexType = item.type();
                        } else if (item.type().ordinal() > mutexType.ordinal()) {
                            upgrades.remove(mutexType);
                            upgrades.put(item.type(), 1);
                            mutexType = item.type();
                        }
                    } else {
                        Integer levelBefore = upgrades.get(item.type());
                        int upgradeLevel = (levelBefore == null ? 0 : levelBefore);
                        upgradeLevel += item.tier();
                        upgrades.put(item.type(), Math.min(upgradeLevel, upgradable.getValidUpgrades().get(item.type())));
                    }
                }
            }
        }
    }

    public int getLevel(UpgradeType type) {
        return upgrades.getOrDefault(type, 0);
    }
}
