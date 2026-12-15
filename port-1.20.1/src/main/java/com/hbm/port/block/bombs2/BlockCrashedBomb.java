package com.hbm.port.block.bombs2;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.BombExplosion;
import com.hbm.port.block.bomb.nuke.NukeBalefireExplosion;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.nuke.NukeConfig;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class BlockCrashedBomb extends BaseEntityBlock implements BombBlock, ISpecialToolable {
    static final IntegerProperty TYPE = IntegerProperty.create("dud", 0, 3);
    private static final float[] DOSE = {1, 0, 0.25F, 0.5F};

    BlockCrashedBomb() { super(Bombs2Registration.iron(-1, 6000).noOcclusion()); }

    static ItemStack stack(int type) {
        ItemStack stack = new ItemStack(Bombs2Registration.CRASHED_BOMB.get());
        if (type != 0) stack.getOrCreateTagElement("BlockStateTag").putString("dud", Integer.toString(type));
        return stack;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(TYPE); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DudEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Bombs2Registration.DUD.get(), BlockCrashedBomb::irradiate);
    }

    static void irradiate(Level level, BlockPos pos, BlockState state, DudEntity dud) {
        int type = state.getValue(TYPE);
        if (type == 1 || (level.getGameTime() & 1) != 0) return;
        Vec3 c = pos.getCenter();
        double range = type == 0 ? 15 : 10;
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(range))) {
            double distance = c.distanceTo(living.getBoundingBox().getCenter());
            if (distance <= range) RadiationContamination.contaminate(living, RadiationContamination.ContaminationType.CREATIVE,
                    DOSE[type] * (float) (1 - distance / range));
        }
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.DEFUSER) return false;
        if (level.isClientSide) return true;
        Vec3 c = pos.getCenter();
        int type = level.getBlockState(pos).getValue(TYPE);
        if (type == 0) drop(level, c, "egg_balefire_shard", 1);
        else drop(level, c, "ball_tnt", type == 1 ? 16 : 8);
        if (type >= 2) drop(level, c, "billet_plutonium", type == 2 ? 4 : 2);
        if (type == 3) drop(level, c, "ingot_cobalt", 12);
        level.destroyBlock(pos, false);
        return true;
    }

    private void drop(Level level, Vec3 c, String id, int count) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id)), count);
        level.addFreshEntity(new ItemEntity(level, c.x, c.y, c.z, stack));
    }

    @Override public BombReturnCode explode(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return BombReturnCode.DETONATED;
        int type = level.getBlockState(pos).getValue(TYPE);
        level.removeBlock(pos, false);
        Vec3 c = pos.getCenter();
        switch (type) {
            case 0 -> level.addFreshEntity(NukeBalefireExplosion.create(level, pos.getX(), pos.getY(), pos.getZ(),
                    (int) (NukeConfig.FATMAN_RADIUS * 1.25)));
            case 1 -> conventional(server, c);
            case 2 -> level.addFreshEntity(NukeExplosion.statFac(level, 35, c.x, c.y, c.z));
            case 3 -> level.addFreshEntity(NukeExplosion.statFac(level, 25, c.x, c.y, c.z).moreFallout(25));
        }
        if (type != 1) {
            PoweredBomb.sound(level, c, "mukeexplosion", 15, 1);
            Bombs2Registration.mushroom(server, c, type == 0);
        }
        return BombReturnCode.DETONATED;
    }

    private void conventional(ServerLevel level, Vec3 c) {
        double size = 35 * 2 * 1.5;
        for (Entity entity : level.getEntities(null, new AABB(c, c).inflate(size + 1))) {
            double distance = Math.sqrt(entity.getBoundingBox().distanceToSqr(c)) / size;
            if (distance > 1) continue;
            double density = Explosion.getSeenPercent(c, entity);
            for (Direction side : Direction.values()) {
                if (density == 1) break;
                density = Math.max(density, Explosion.getSeenPercent(c.relative(side, 5), entity));
            }
            double k = (1 - distance) * density;
            Vec3 impulse = entity.getEyePosition().subtract(c).normalize().scale(k);
            entity.push(impulse.x, impulse.y, impulse.z);
            entity.hurtMarked = true;
            entity.hurt(level.damageSources().explosion(null, null), (int) ((k * k + k) / 2 * 8 * size + 1));
        }
        BombExplosion.standard(level, null, c.x, c.y, c.z, 35, 24, BombExplosion.DropMode.NONE, false, false, 0);
    }
}

final class DudEntity extends BlockEntity {
    DudEntity(BlockPos pos, BlockState state) { super(Bombs2Registration.DUD.get(), pos, state); }
    @Override public AABB getRenderBoundingBox() { return INFINITE_EXTENT_AABB; }
}
