package com.hbm.port.item.armorfood;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code ItemPeas} ({@code peas}): right-click consumes one item (unless creative) and
 * despawns every {@code EntityQuackos} within the 50-block expanded bounding box. The duck
 * entity is not ported, so the lookup is by the original registry id and is a no-op while the
 * entity type is absent; the item and its desc tooltip are the original ones.
 */
public class PeasItem extends Item {
    private static final ResourceLocation QUACKOS = new ResourceLocation("hbm", "entity_quackos");

    public PeasItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!level.isClientSide && ForgeRegistries.ENTITY_TYPES.containsKey(QUACKOS)) {
            var type = ForgeRegistries.ENTITY_TYPES.getValue(QUACKOS);
            for (Entity entity : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(50D, 50D, 50D), e -> e.getType() == type)) {
                entity.discard();
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.peas.desc");
    }
}
