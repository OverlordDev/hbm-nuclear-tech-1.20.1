package com.hbm.port.block.bombs2;

import com.hbm.port.api.energy.IEnergyHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.registries.ForgeRegistries;

final class BombFloat extends PoweredBomb {
    private final boolean emp;

    BombFloat(boolean emp) {
        super(5, 200);
        this.emp = emp;
    }

    @Override
    void detonate(ServerLevel level, BlockPos pos) {
        Vec3 origin = Vec3.atLowerCornerOf(pos);
        sound(level, origin, "sparkshoot", 5, level.random.nextFloat() * 0.2F + 0.9F);
        level.removeBlock(pos, false);
        int r = emp ? 50 : 15;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -r; x < r; x++) for (int y = -r; y < r; y++) for (int z = -r; z < r; z++) {
            if (x * x + y * y + z * z >= r * r / 2) continue;
            cursor.setWithOffset(pos, x, y, z);
            if (emp) {
                BlockEntity tile = level.getBlockEntity(cursor);
                if (tile != null) drain(level, cursor, tile);
            } else {
                BlockState state = level.getBlockState(cursor);
                if (state.isAir()) continue;
                level.removeBlock(cursor, false);
                level.setBlockAndUpdate(cursor.above(50), state);
            }
        }
        if (emp) {
            BombEffect wave = new BombEffect(Bombs2Registration.WAVE.get(), level);
            wave.setPos(pos.getCenter());
            level.addFreshEntity(wave);
            return;
        }
        for (Entity entity : level.getEntities(null, new AABB(origin, origin).inflate(16))) {
            if (entity.position().distanceTo(origin) > 30) continue;
            if (entity instanceof Mob mob) {
                mob.setCustomName(Component.literal(mob instanceof Sheep ? "jeb_" : level.random.nextBoolean() ? "Dinnerbone" : "Grumm"));
            }
            if (entity.getEyePosition().distanceTo(origin) < 15) entity.teleportTo(entity.getX(), entity.getY() + 50, entity.getZ());
        }
    }

    private void drain(ServerLevel level, BlockPos pos, BlockEntity tile) {
        boolean scrap = false;
        if (tile instanceof IEnergyHandler handler) {
            handler.setPower(0);
            tile.setChanged();
            scrap = level.random.nextInt(5) == 0;
        }
        boolean provider = false;
        for (Direction side : Direction.values()) {
            IEnergyStorage power = tile.getCapability(ForgeCapabilities.ENERGY, side).orElse(null);
            if (power == null || !power.canExtract()) continue;
            provider = true;
            power.extractEnergy(power.getEnergyStored(), false);
        }
        if (provider) scrap |= level.random.nextInt(5) <= 1;
        if (scrap) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "block_electrical_scrap"));
            if (block != null && block != net.minecraft.world.level.block.Blocks.AIR) level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
    }
}
