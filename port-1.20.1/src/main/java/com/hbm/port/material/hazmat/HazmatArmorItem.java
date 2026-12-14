package com.hbm.port.material.hazmat;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A hazmat suit piece. All vanilla armour behaviour (slot, defense, durability, repair) comes
 * from the original 1.7.10 {@code ArmorMaterial}; this subclass adds the radiation coefficient
 * the original {@code HazmatRegistry} assigned to the item.
 *
 * <p>The original helmets were {@code ArmorHazmatMask}/{@code IGasMask} full hoods: filterable
 * with an empty blacklist, so the helmet pieces carry the mask slice's filter slot (stored in
 * {@code hfrFilter}) while plate, legs and boots stay plain. The blur overlay and the red/grey
 * custom M65 models still have no port equivalent, so every helmet uses the set's ordinary
 * armour layer. The full-set bonus itself is just the four independent registry entries in
 * 1.7.10, so the per-piece values below are the complete original behaviour.</p>
 */
public class HazmatArmorItem extends HbmArmorItem implements GasMask {
    private final double fullSetResistance;
    private final Set<HazardClass> helmetHazards;

    public HazmatArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String outerTexture,
            String innerTexture, double fullSetResistance, Set<HazardClass> helmetHazards) {
        super(material, type, outerTexture, innerTexture, new Item.Properties().stacksTo(1));
        this.fullSetResistance = fullSetResistance;
        this.helmetHazards = Set.copyOf(helmetHazards);
    }

    /** The original {@code HazmatRegistry} full-set coefficient: 0.6, 1.0, 2.0 or 1.7. */
    public double getFullSetResistance() {
        return fullSetResistance;
    }

    @Override
    public double getRadiationResistance() {
        return fullSetResistance * HazmatProtection.share(getType());
    }

    @Override
    public Set<HazardClass> getBaseHazards() {
        return getType() == ArmorItem.Type.HELMET ? helmetHazards : Set.of();
    }

    @Override
    public Set<HazardClass> getBlacklist() {
        return Set.of();
    }

    @Override
    public ItemStack getFilter(ItemStack stack) {
        return getType() == ArmorItem.Type.HELMET ? GasMaskFilters.get(stack) : null;
    }

    @Override
    public void installFilter(ItemStack stack, ItemStack filter) {
        if (getType() == ArmorItem.Type.HELMET) GasMaskFilters.install(stack, filter);
    }

    @Override
    public void damageFilter(ItemStack stack, int damage) {
        if (getType() == ArmorItem.Type.HELMET) GasMaskFilters.damage(stack, damage);
    }

    @Override
    public boolean isFilterApplicable(ItemStack stack, ItemStack filter) {
        return getType() == ArmorItem.Type.HELMET;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (getType() == ArmorItem.Type.HELMET && GasMaskFilters.tryRemoveOnUse(stack, player)) {
            return InteractionResultHolder.success(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (getType() == ArmorItem.Type.HELMET) {
            GasMaskFilters.addTooltip(stack, Set.of(), lines, level, flag);
        }
    }
}
