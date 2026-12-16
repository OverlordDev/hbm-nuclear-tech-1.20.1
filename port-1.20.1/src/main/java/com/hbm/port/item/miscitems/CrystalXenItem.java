package com.hbm.port.item.miscitems;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of the {@code crystal_xen} branch of {@code ItemDrop}: a dropped crystal on the ground
 * lifts the blocks in a 25 radius sphere by 75 blocks ({@code ExplosionChaos.floater}) and moves
 * entities inside 25 blocks up by 75 (with the original Dinnerbone/Grumm/jeb_ naming), then
 * disappears. The config flag {@code WeaponConfig.dropCrys} defaults to true and is not exposed.
 */
public class CrystalXenItem extends Item {
    public CrystalXenItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity == null || entity.level().isClientSide) return false;
        if (!entity.onGround()) return false;
        int x = (int) Math.floor(entity.getX());
        int y = (int) Math.floor(entity.getY());
        int z = (int) Math.floor(entity.getZ());
        floater(entity.level(), x, y, z, 25, 75);
        move(entity.level(), x, y, z, 25, 0, 75, 0);
        entity.discard();
        return true;
    }

    /** Port of {@code ExplosionChaos.floater}. */
    public static void floater(Level world, int x, int y, int z, int radi, int height) {
        int r = radi;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int X = xx + x;
            int XX = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int Y = yy + y;
                int YY = XX + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    int Z = zz + z;
                    int ZZ = YY + zz * zz;
                    if (ZZ >= r22) continue;
                    BlockPos pos = new BlockPos(X, Y, Z);
                    BlockState saved = world.getBlockState(pos);
                    world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    if (!saved.isAir()) world.setBlock(new BlockPos(X, Y + height, Z), saved, 2);
                }
            }
        }
    }

    /** Port of {@code ExplosionChaos.move}. */
    public static void move(Level world, int x, int y, int z, int radius, int a, int b, int c) {
        float f = radius;
        double wat = radius;
        radius *= 2.0F;
        int i = (int) Math.floor(x - wat - 1.0D);
        int j = (int) Math.floor(x + wat + 1.0D);
        int k = (int) Math.floor(y - wat - 1.0D);
        int i2 = (int) Math.floor(y + wat + 1.0D);
        int l = (int) Math.floor(z - wat - 1.0D);
        int j2 = (int) Math.floor(z + wat + 1.0D);
        List<Entity> list = world.getEntities(null, new AABB(i, k, l, j, i2, j2));
        for (Entity entity : list) {
            double d4 = entity.distanceToSqr(x, y, z) / ((double) radius * radius);
            // The original compared the Euclidean distance / radius; square-root keeps that test.
            d4 = Math.sqrt(d4);
            if (d4 > 1.0D) continue;
            double d5 = entity.getX() - x;
            double d6 = entity.getY() + entity.getEyeHeight() - y;
            double d7 = entity.getZ() - z;
            if (entity instanceof LivingEntity && !(entity instanceof Sheep)) {
                if (world.random.nextInt(2) == 0) entity.setCustomName(net.minecraft.network.chat.Component.literal("Dinnerbone"));
                else entity.setCustomName(net.minecraft.network.chat.Component.literal("Grumm"));
            }
            if (entity instanceof Sheep) entity.setCustomName(net.minecraft.network.chat.Component.literal("jeb_"));
            double d9 = Math.sqrt(d5 * d5 + d6 * d6 + d7 * d7);
            if (d9 < wat) entity.setPos(entity.getX() + a, entity.getY() + b, entity.getZ() + c);
        }
        radius = (int) f;
    }
}
