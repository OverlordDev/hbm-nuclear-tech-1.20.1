package com.hbm.port.block.machines3;

import com.hbm.port.machine.autosawicf.BlenderDamageType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class Thresher {
    static void tick(MachineEntity m, long time) {
        if (m.suspended) return;
        ServerLevel level = (ServerLevel) m.getLevel();
        if (time % 20 == 0) {
            m.on = m.input.getFill() > 0;
            if (m.on) m.input.setFill(m.input.getFill() - 1);
        }
        if (!m.on) return;
        if (m.phase == 0 && --m.delay <= 0) m.phase = 1;
        if (m.phase == 1) {
            m.angle += 82.5F / 60;
            if (m.angle >= 82.5F) m.phase = 2;
        } else if (m.phase == 2) {
            m.angle -= 82.5F / 60;
            if (m.angle <= 0) {
                m.angle = 0;
                m.phase = 0;
                m.delay = 200 + level.random.nextInt(100);
            }
        }
        if (m.angle == 0) return;
        Direction facing = m.getBlockState().getValue(MachineBlock.FACING);
        Direction across = facing.getClockWise();
        double reach = 3 + 8 * Math.cos(Math.toRadians(82.5 - m.angle));
        double x = m.core.getX() + .5 + reach * facing.getStepX();
        double z = m.core.getZ() + .5 + reach * facing.getStepZ();
        int y = m.core.getY();
        for (int i = -3; i <= 3; i++) {
            BlockPos pos = BlockPos.containing(x, y, z).relative(across, i);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            Block block = state.getBlock();
            boolean crop = block instanceof BonemealableBlock || state.is(Blocks.NETHER_WART) || state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN);
            if (!crop && state.isRedstoneConductor(level, pos)) {
                m.phase = 2;
                break;
            }
            if (block instanceof DoublePlantBlock) {
                if (state.is(Blocks.SUNFLOWER) && level.random.nextInt(250) == 0) drop(m, new ItemStack(Items.SUNFLOWER));
                if (state.is(Blocks.TALL_GRASS) && level.random.nextInt(100) == 0) drop(m, new ItemStack(Items.WHEAT_SEEDS));
            } else if (state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS)) {
                BlockPos base = level.getBlockState(pos.below()).is(block) ? pos.below() : pos;
                for (int j = 2; j > 0; j--) if (level.getBlockState(base.above(j)).is(block)) harvest(m, base.above(j), false);
            } else if (crop && !(block instanceof StemBlock)) {
                if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) < 3) continue;
                if (block instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state, false)) continue;
                harvest(m, pos, true);
            }
        }
        AABB area = new AABB(x, y, z, x, y + 1, z).inflate(facing.getStepX() == 0 ? 4.5 : .5, 0, facing.getStepZ() == 0 ? 4.5 : .5);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!entity.isAlive() || !entity.hurt(BlenderDamageType.of(level), 100)) continue;
            if (entity instanceof Enemy && !entity.isAlive()) drop(m, new ItemStack(Machines3Registration.item("nitra_small")));
            level.playSound(null, entity.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 2, .95F + level.random.nextFloat() * .2F);
            int count = Math.min((int) Math.ceil(entity.getMaxHealth() / 4), 250);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                    entity.getX(), entity.getY(.5), entity.getZ(), count * 4, 0, 0, 0, .1);
        }
    }

    static void harvest(MachineEntity m, BlockPos pos, boolean replant) {
        ServerLevel level = (ServerLevel) m.getLevel();
        BlockState state = level.getBlockState(pos);
        BlockState replacement = Blocks.AIR.defaultBlockState();
        for (ItemStack stack : Block.getDrops(state, level, pos, level.getBlockEntity(pos))) {
            if (replant && replacement.isAir() && stack.getItem() instanceof BlockItem seed && seed.getBlock() instanceof BushBlock
                    && seed.getBlock().defaultBlockState().canSurvive(level, pos)) {
                replacement = seed.getBlock().defaultBlockState();
                stack.shrink(1);
            }
            drop(m, stack);
        }
        if (state.is(Blocks.WHEAT) && replacement.isAir()) replacement = Blocks.WHEAT.defaultBlockState();
        level.levelEvent(2001, pos, Block.getId(state));
        level.setBlockAndUpdate(pos, replacement);
    }

    private static void drop(MachineEntity m, ItemStack stack) {
        if (stack.isEmpty()) return;
        Direction dir = m.getBlockState().getValue(MachineBlock.FACING);
        ItemEntity entity = new ItemEntity(m.getLevel(), m.core.getX() + .5 - dir.getStepX() * .75, m.core.getY(),
                m.core.getZ() + .5 - dir.getStepZ() * .75, stack);
        entity.setPickUpDelay(10);
        entity.setDeltaMovement(.2 - dir.getStepX() * .2, entity.getDeltaMovement().y, -dir.getStepZ() * .2);
        m.getLevel().addFreshEntity(entity);
    }
}
