package com.hbm.port.block.tanks;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.material.armor.mask.MaskProtection;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** BlockGasClorine for standalone use until the gas slice provides hbm:chlorine_gas. */
final class ChlorineGasBlock extends Block {
    ChlorineGasBlock() { super(Properties.of().strength(0).noCollission().noOcclusion().replaceable().noLootTable()); }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 10);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.removeBlock(pos, false);
            return;
        }
        BlockPos next = random.nextInt(5) == 0 ? pos.above() : pos.below();
        if (!level.isEmptyBlock(next)) next = pos.relative(Direction.from3DDataValue(2 + random.nextInt(4)));
        if (level.isEmptyBlock(next) && !level.isOutsideBuildHeight(next)) {
            level.removeBlock(pos, false);
            level.setBlockAndUpdate(next, state);
        } else level.scheduleTick(pos, this, 2);
    }

    @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) poison(living, false);
    }

    static void poison(LivingEntity living, boolean cloud) {
        ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
        Set<HazardClass> protection = MaskProtection.getProtection(head);
        if (head.getItem() instanceof HbmArmorItem armor) protection.addAll(armor.getAbilities().hazardClasses());
        if (protection.contains(HazardClass.GAS_LUNG) || cloud && protection.contains(HazardClass.GAS_BLISTERING)) {
            GasMaskFilters.damage(head, 1);
            return;
        }
        living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        living.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 2));
        living.addEffect(new MobEffectInstance(MobEffects.WITHER, 20, 1));
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1));
        living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600, 2));
    }
}
