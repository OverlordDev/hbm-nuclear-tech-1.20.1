package com.hbm.port.item.leftovers;

import com.hbm.port.block.bomb.nuke.NukeBomb2Effects;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * {@code WeaponizedCell} (the rigged star blaster cell): after 50 seconds on the ground, or as soon as it burns, it goes
 * off as a fleija explosion of radius 100. Before that it smokes, with more and more sparks as the timer runs out.
 */
public class WeaponizedCellItem extends Item {
    public static final int FUSE = 50 * 20;
    public static final int RADIUS = 100;

    public WeaponizedCellItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** Whether the dropped cell blows up now. */
    public static boolean shouldExplode(ItemEntity entity) {
        return entity.tickCount > FUSE || entity.isOnFire();
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (shouldExplode(entity)) {
            if (!level.isClientSide) {
                if (level instanceof ServerLevel) {
                    NukeBomb2Effects.fleija(level, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), RADIUS);
                }
                entity.discard();
            }
            return false;
        }
        int randy = Math.max(FUSE - entity.tickCount, 1);
        if (level.random.nextInt(FUSE) >= randy) {
            level.addParticle(ParticleTypes.FLAME, entity.getX() + level.random.nextGaussian() * entity.getBbWidth() / 2,
                    entity.getY() + level.random.nextGaussian() * entity.getBbHeight(),
                    entity.getZ() + level.random.nextGaussian() * entity.getBbWidth() / 2, 0, 0, 0);
        } else {
            level.addParticle(ParticleTypes.SMOKE, entity.getX() + level.random.nextGaussian() * entity.getBbWidth() / 2,
                    entity.getY() + level.random.nextGaussian() * entity.getBbHeight(),
                    entity.getZ() + level.random.nextGaussian() * entity.getBbWidth() / 2, 0, 0, 0);
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("A charged energy cell, rigged to explode"));
        tooltip.add(Component.literal("when left on the floor for too long."));
    }
}
