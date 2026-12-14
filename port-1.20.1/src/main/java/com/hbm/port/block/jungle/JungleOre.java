package com.hbm.port.block.jungle;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

final class JungleOre extends Block {
    private final Supplier<MobEffect> effect;
    private final int amplifier;

    JungleOre(Supplier<MobEffect> effect, int amplifier) {
        super(JungleRegistration.stone(15, 360).lightLevel(state -> 5));
        this.effect = effect;
        this.amplifier = amplifier;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(effect.get(), 15 * 20, amplifier));
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.getBlockState(pos.below()).is(OilRegistration.ORE_OIL_EMPTY.get())) {
            level.setBlockAndUpdate(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState());
            level.setBlockAndUpdate(pos.below(), OilRegistration.ORE_OIL.get().defaultBlockState());
        }
    }
}

final class FragileBrick extends Block {
    FragileBrick() { super(JungleRegistration.stone(15, 360)); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide) level.destroyBlock(pos, false);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.destroyBlock(pos, false);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this)) {
            for (Direction dir : Direction.values()) {
                BlockPos adjacent = pos.relative(dir);
                if (level.getBlockState(adjacent).is(this)) level.scheduleTick(adjacent, this, level.random.nextInt(4) + 8);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}

final class JungleCircle extends Block {
    JungleCircle() { super(JungleRegistration.stone(15, 360)); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var held = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && held.is(JungleRegistration.MECH_KEY.get())) {
            var type = ForgeRegistries.ENTITY_TYPES.getValue(JungleRegistration.id("entity_balls_o_tron"));
            if (type != null && type.create(server) instanceof Mob bot) {
                bot.moveTo(pos.getX() + 0.5, 300, pos.getZ() + 0.5, 0, 0);
                bot.setDeltaMovement(0, -1, 0);
                bot.finalizeSpawn(server, server.getCurrentDifficultyAt(bot.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
                server.addFreshEntity(bot);
            }
            held.shrink(1);
            level.setBlockAndUpdate(pos, DecoRegistration.BRICK_JUNGLE_CRACKED.get().defaultBlockState());
        }
        return InteractionResult.PASS;
    }
}
