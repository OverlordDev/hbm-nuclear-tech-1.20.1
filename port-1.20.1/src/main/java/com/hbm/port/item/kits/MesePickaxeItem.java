package com.hbm.port.item.kits;

import com.hbm.port.material.tool.HbmPickaxeItem;
import com.hbm.port.material.tool.advanced.AdvancedToolMaterial;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ModItems.mese_pickaxe}: a {@code MINER} {@code ItemToolAbility} with the
 * original MESE material (level 4, 0 uses / unbreakable, efficiency 100, damage bonus 0,
 * enchantability 200, repair item {@code plate_paa}) and the original ability list that exists
 * in the port: HAMMER 2, HAMMER_FLAT 2, RECURSION 2, SILK 0, LUCK 5, EXPLOSION 3, STUN 3 and
 * BEHEADER 0. The CRYSTALLIZER harvest ability, PHOSPHORUS weapon ability and depth-rock
 * breaker modifier are not present in the port's ability framework; see
 * {@code merge/kits1/NOTES.md}. Stack size 1 as in {@code ItemTool}.
 */
public class MesePickaxeItem extends HbmPickaxeItem {
    public static final AdvancedToolMaterial MESE = new AdvancedToolMaterial("mese", 0, 100.0F, 200, 4,
            () -> BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "plate_paa")));

    public MesePickaxeItem() {
        super(MESE, 34.0F, -2.8F, new Item.Properties().stacksTo(1));
        this.addAbility(IToolAreaAbility.HAMMER, 2);
        this.addAbility(IToolAreaAbility.HAMMER_FLAT, 2);
        this.addAbility(IToolAreaAbility.RECURSION, 2);
        this.addAbility(IToolHarvestAbility.SILK, 0);
        this.addAbility(IToolHarvestAbility.LUCK, 5);
        this.addAbility(IToolAreaAbility.EXPLOSION, 3);
        this.addAbility(IWeaponAbility.STUN, 3);
        this.addAbility(IWeaponAbility.BEHEADER, 0);
    }

    /** Original {@code ItemToolAbility} constructor total attack damage is 35 (modifier 34). */
    public static float attackTotal() { return 35.0F; }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return ItemStack.EMPTY;
    }
}
