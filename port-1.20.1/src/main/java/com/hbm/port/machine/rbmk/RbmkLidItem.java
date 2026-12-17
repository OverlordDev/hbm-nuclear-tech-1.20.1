package com.hbm.port.machine.rbmk;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Port of {@code ItemRBMKLid}: right click an uncovered RBMK column to put a cover panel on it. Control columns have
 * their own fixed cover and refuse the panel. A screwdriver takes the panel off again (see {@link RbmkColumnBlock}).
 */
public class RbmkLidItem extends Item {
    public final int lid;

    public RbmkLidItem(int lid, Properties properties) {
        super(properties);
        this.lid = lid;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof RbmkColumnEntity column)) return InteractionResult.PASS;
        if (!column.isLidRemovable() || column.hasLid()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            column.setLid(this.lid);
            level.playSound(null, pos, this.lid == RbmkColumnEntity.LID_GLASS ? SoundEvents.GLASS_PLACE : SoundEvents.STONE_PLACE,
                    SoundSource.BLOCKS, 1F, 0.8F);
            var player = context.getPlayer();
            if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
