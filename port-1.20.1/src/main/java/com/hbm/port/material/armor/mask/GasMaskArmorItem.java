package com.hbm.port.material.armor.mask;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.hazmat.HazmatProtection;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A filterable gas mask helmet: {@code ArmorGasMask} on vanilla iron stats (165 durability,
 * defense 2, enchantment 9, iron repair) with its flat {@code HazmatRegistry} value. The custom
 * {@code ModelGasMask}/{@code ModelM65} biped models and blur overlays are not ported, so the
 * worn mask keeps the ordinary iron armor layer like the existing {@code gas_mask}.
 */
public class GasMaskArmorItem extends ArmorItem implements GasMask, HazmatProtection {
    private final double radiationResistance;
    private final Set<HazardClass> baseHazards;
    private final Set<HazardClass> blacklist;

    public GasMaskArmorItem(ArmorMaterial material, double radiationResistance,
            Set<HazardClass> baseHazards, Set<HazardClass> blacklist) {
        super(material, ArmorItem.Type.HELMET, new Properties().stacksTo(1));
        this.radiationResistance = radiationResistance;
        this.baseHazards = Set.copyOf(baseHazards);
        this.blacklist = Set.copyOf(blacklist);
    }

    @Override
    public double getRadiationResistance() {
        return radiationResistance;
    }

    @Override
    public Set<HazardClass> getBaseHazards() {
        return baseHazards;
    }

    @Override
    public Set<HazardClass> getBlacklist() {
        return blacklist;
    }

    @Override
    public ItemStack getFilter(ItemStack stack) {
        return GasMaskFilters.get(stack);
    }

    @Override
    public void installFilter(ItemStack stack, ItemStack filter) {
        GasMaskFilters.install(stack, filter);
    }

    @Override
    public void damageFilter(ItemStack stack, int damage) {
        GasMaskFilters.damage(stack, damage);
    }

    @Override
    public boolean isFilterApplicable(ItemStack stack, ItemStack filter) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (GasMaskFilters.tryRemoveOnUse(stack, player)) {
            return InteractionResultHolder.success(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        GasMaskFilters.addTooltip(stack, blacklist, lines, level, flag);
    }
}
