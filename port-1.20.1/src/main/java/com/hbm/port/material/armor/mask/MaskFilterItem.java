package com.hbm.port.material.armor.mask;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.sound.HbmSounds;
import java.util.Set;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * {@code ItemFilter}: 20000 durability, right-click installs it into the worn gas mask and hands
 * back the previously fitted filter. The {@code FILTER_SCREW} sound event is not ported.
 */
public class MaskFilterItem extends Item {
    private final Set<HazardClass> hazards;

    public MaskFilterItem(Set<HazardClass> hazards) {
        super(new Properties().stacksTo(1).durability(20000));
        this.hazards = Set.copyOf(hazards);
    }

    public Set<HazardClass> getHazards() {
        return hazards;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack filter = player.getItemInHand(hand);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof GasMask mask) || !mask.isFilterApplicable(helmet, filter)) {
            return InteractionResultHolder.pass(filter);
        }
        ItemStack current = mask.getFilter(helmet);
        mask.installFilter(helmet, filter.copy());
        if (!level.isClientSide) HbmSounds.playAt(player, "item.gasmaskScrew", 1.0F, 1.0F);
        return InteractionResultHolder.success(current == null ? ItemStack.EMPTY : current);
    }
}
