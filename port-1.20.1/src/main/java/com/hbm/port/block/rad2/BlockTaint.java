package com.hbm.port.block.rad2;

import com.hbm.port.item.med.MedRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.BlockTaint} ({@code taint}): Material.iron, hardness 15,
 * resistance 10, gray map color, no drops, random ticking, tooltip
 * "DO NOT TOUCH, BREATHE OR STARE AT.", collision box height 0.75.
 *
 * <p>The original metadata 0..15 is the port's {@code age} property. On a random tick with age
 * below 15, every offset in a 3-block cube whose Manhattan distance is at most 4 rolls a 25%
 * chance. Air and bedrock are skipped; any other block (including existing taint with lower age)
 * becomes taint with {@code age + 1}, or {@code age + 3} when none of the six neighbors of the
 * target is air, skipping values above 15. A second 25% roll spawns an {@code EntityFallingBlock}
 * of the new taint state when the block below the target is air, fire, water or lava. The port
 * keeps the source taint in place for the rest of that random tick and a one-tick scheduled block
 * tick clears it, matching {@code EntityFallingBlock}'s first update; the modern falling entity
 * handles the fall and landing.</p>
 *
 * <p>Entity contact multiplies motion X and Z by 0.6 and, for living entities, rolls 1 in 50 to
 * apply the taint effect for 15 seconds at amplifier {@code 15 - age} with an empty curative
 * list. The original tainted creeper and taint-crab conversions are skipped because those mobs
 * are not ported.</p>
 */
final class BlockTaint extends Block {
    static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private static final VoxelShape COLLISION = Shapes.box(0D, 0D, 0D, 1D, 0.75D, 1D);

    BlockTaint(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return COLLISION;
    }

    /** {@code BlockFalling.func_149831_e}: air, vanilla fire, water or lava directly below. */
    static boolean canFallBelow(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.FIRE) || state.is(Blocks.WATER) || state.is(Blocks.LAVA);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int meta = state.getValue(AGE);
        if (meta >= 15) return;
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) for (int k = -3; k <= 3; k++) {
            if (Math.abs(i) + Math.abs(j) + Math.abs(k) > 4) continue;
            if (random.nextFloat() > 0.25F) continue;
            BlockPos target = pos.offset(i, j, k);
            BlockState targetState = level.getBlockState(target);
            if (targetState.isAir() || targetState.is(Blocks.BEDROCK)) continue;
            int targetMeta = meta + 1;
            boolean hasAir = false;
            for (Direction direction : Direction.values()) {
                if (level.getBlockState(target.relative(direction)).isAir()) {
                    hasAir = true;
                    break;
                }
            }
            if (!hasAir) targetMeta = meta + 3;
            if (targetMeta > 15) continue;
            if (targetState.is(this) && targetState.getValue(AGE) >= targetMeta) continue;
            BlockState next = defaultBlockState().setValue(AGE, targetMeta);
            level.setBlock(target, next, 3);
            if (random.nextFloat() < 0.25F && canFallBelow(level, target.below())) {
                FallingBlockEntity falling = FallingBlockEntity.fall(level, target, next);
                falling.dropItem = true;
                level.setBlock(target, next, 3);
                level.scheduleTick(target, this, 1);
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        int meta = state.getValue(AGE);
        int amplifier = 15 - meta;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 0.6D, motion.y, motion.z * 0.6D);
        if (entity instanceof LivingEntity living && level.random.nextInt(50) == 0) {
            MobEffectInstance effect = new MobEffectInstance(MedRegistration.TAINT_EFFECT.get(),
                    15 * 20, amplifier);
            effect.setCurativeItems(new ArrayList<>());
            living.addEffect(effect);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("DO NOT TOUCH, BREATHE OR STARE AT."));
    }
}
