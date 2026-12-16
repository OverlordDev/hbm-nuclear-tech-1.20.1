package com.hbm.port.entity.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code EntityItemBuoyant}: an item entity pushed up 0.045/tick while in source water. */
public class ItemBuoyantEntity extends ItemEntity {
    public ItemBuoyantEntity(EntityType<? extends ItemBuoyantEntity> type, Level level) {
        super(type, level);
    }

    public ItemBuoyantEntity(Level level, double x, double y, double z, ItemStack stack) {
        this(FxEntityRegistration.ITEM_BUOYANT.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
    }

    @Override
    public void tick() {
        BlockPos pos = BlockPos.containing(this.getX(), this.getY() - 0.0625D, this.getZ());
        BlockState state = this.level().getBlockState(pos);
        if (state.is(Blocks.WATER) && state.hasProperty(LiquidBlock.LEVEL)
                && state.getValue(LiquidBlock.LEVEL) < 8) {
            var motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, motion.y + 0.045D, motion.z);
        }
        super.tick();
    }
}
