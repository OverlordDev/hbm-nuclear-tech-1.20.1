package com.hbm.port.item.leftovers;

import com.hbm.port.block.multiblock.MultiblockHelper;
import com.hbm.port.machine.rbmk.RbmkColumnEntity;
import com.hbm.port.machine.zirnox.ZirnoxEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * {@code ItemDyatlov}: right click an RBMK column to melt it down on the spot, or a ZIRNOX to heat its core to 200,000.
 */
public class MeltdownToolItem extends Item {
    public static final int ZIRNOX_HEAT = 200_000;

    public MeltdownToolItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof RbmkColumnEntity column) {
            column.meltdown();
            return InteractionResult.SUCCESS;
        }
        BlockEntity core = MultiblockHelper.getCoreEntity(level, pos);
        if (core instanceof ZirnoxEntity zirnox) {
            zirnox.heat = ZIRNOX_HEAT;
            zirnox.setChanged();
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
