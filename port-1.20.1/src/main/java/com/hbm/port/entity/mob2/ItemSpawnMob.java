package com.hbm.port.entity.mob2;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.items.special.ItemChopper} for the chopper, UFO and duck branches.
 * The worm branch stays in {@code com.hbm.port.entity.mob.ItemSpawnWorm}.
 *
 * <p>Use on a block spawns the creature at the clicked face (+0.5 on X/Z); right-clicking a
 * liquid block spawns at the liquid block coordinates; a named stack names living spawns;
 * survival use consumes one item. {@code spawn_ufo} adds 35 to the spawn height and starts with
 * {@code scanCooldown = 100}, exactly like the original {@code spawnCreature}.</p>
 */
public class ItemSpawnMob extends Item {
    public enum Kind {
        CHOPPER("spawn_chopper", 1),
        UFO("spawn_ufo", 1),
        DUCK("spawn_duck", 16);

        public final String id;
        public final int stackSize;

        Kind(String id, int stackSize) {
            this.id = id;
            this.stackSize = stackSize;
        }
    }

    private final Kind kind;

    public ItemSpawnMob(Kind kind) {
        super(new Item.Properties().stacksTo(kind.stackSize));
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    /** {@code ItemChopper.spawnCreature}. */
    @Nullable
    public Entity spawnCreature(Level level, double x, double y, double z, ItemStack stack) {
        Entity entity;
        switch (this.kind) {
            case CHOPPER -> entity = new EntityHunterChopper(Mob2Registration.HUNTER_CHOPPER.get(), level);
            case UFO -> {
                EntityUFO ufo = new EntityUFO(Mob2Registration.UFO.get(), level);
                ufo.scanCooldown = 100;
                y += 35.0D;
                entity = ufo;
            }
            case DUCK -> entity = new EntityDuck(Mob2Registration.DUCK.get(), level);
            default -> entity = null;
        }
        if (entity == null) return null;
        entity.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(living.getYRot());
            living.yBodyRot = living.getYRot();
            if (stack.hasCustomHoverName()) living.setCustomName(stack.getHoverName());
            if (living instanceof Mob mob && level instanceof ServerLevel server) {
                mob.finalizeSpawn(server, server.getCurrentDifficultyAt(mob.blockPosition()),
                        MobSpawnType.SPAWN_EGG, null, null);
            }
        }
        level.addFreshEntity(entity);
        return entity;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        var pos = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Entity entity = spawnCreature(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stack);
        if (entity != null && player != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);
        HitResult hit = player.pick(5.0D, 0.0F, false);
        if (hit instanceof BlockHitResult blockHit
                && !level.getBlockState(blockHit.getBlockPos()).getFluidState().isEmpty()) {
            var pos = blockHit.getBlockPos();
            Entity entity = spawnCreature(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            if (entity != null && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.pass(stack);
    }
}
