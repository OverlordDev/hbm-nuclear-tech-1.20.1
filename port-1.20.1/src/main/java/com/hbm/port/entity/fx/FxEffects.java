package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.block.bomb.nuke.NukeBomb2Effects;
import com.hbm.port.block.bomb.nuke.NukeCloud;
import com.hbm.port.block.bomb.nuke.NukeMK3Explosion;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.gases.GasProtection;
import com.hbm.port.block.rad2.Rad2Registration;
import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockMutatorFire;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.CombatNetwork;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.EntityProcessorStandard;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import com.hbm.port.machine.rbmk.RbmkStage3Registration;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.registries.ForgeRegistries;

/** Shared warhead, EMP, cloud and crater helpers of the fxentities1 effect entities. */
public final class FxEffects {
    private FxEffects() { }

    /* ------------------------------------------------------------------ missiles */

    /** {@code EntityMissileEMP}: {@code ExplosionNukeGeneric.empBlast(..., 50)} plus the wave entity. */
    public static void empBlast(Level level, int x, int y, int z, int radius) {
        int r2 = radius * radius;
        int r22 = r2 / 2;
        for (int xx = -radius; xx < radius; xx++) {
            int xx2 = xx * xx;
            for (int yy = -radius; yy < radius; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -radius; zz < radius; zz++) {
                    if (yy2 + zz * zz >= r22) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.isInWorldBounds(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (!state.hasBlockEntity()) continue;
                    if (level.getBlockEntity(pos) instanceof IEnergyHandler handler) handler.setPower(0);
                    var be = level.getBlockEntity(pos);
                    if (be != null) {
                        be.getCapability(ForgeCapabilities.ENERGY).ifPresent(storage -> {
                            int stored = storage.extractEnergy(Integer.MAX_VALUE, false);
                            if (stored > 0) storage.extractEnergy(Integer.MAX_VALUE, false);
                        });
                    }
                }
            }
        }
    }

    /** {@code EntityMissileTaint}: 5F fire explosion plus 100 taint blocks in an 11^3 cube. */
    public static void taintMissile(Level level, double x, double y, double z, int attempts) {
        level.explode(null, x, y, z, 5F, true, Level.ExplosionInteraction.TNT);
        BlockPos center = BlockPos.containing(x, y, z);
        Block taint = Rad2Registration.TAINT.get();
        for (int i = 0; i < attempts; i++) {
            BlockPos pos = center.offset(level.random.nextInt(11) - 5, level.random.nextInt(11) - 5,
                    level.random.nextInt(11) - 5);
            if (!level.isInWorldBounds(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.isSolidRender(level, pos)) {
                level.setBlock(pos, taint.defaultBlockState(), 2);
            }
        }
    }

    /** {@code EntityMissileMicro}: {@code ExplosionNukeSmall.explode(..., PARAMS_HIGH)}. */
    public static NukeExplosion micronuke(Level level, double x, double y, double z) {
        HbmSounds.play(level, x, y, z, "weapon.mukeExplosion", 15F, 1F);
        NukeExplosion nuke = NukeExplosion.statFac(level, HbmConfig.fatmanRadius(), x, y, z);
        level.addFreshEntity(nuke);
        CombatNetwork.sendAuxMuke(level, x, y, z, level.random.nextInt(100) == 0);
        return nuke;
    }

    /** {@code EntityMissileSchrabidium}: MK3 Fleija at {@code aSchrabRadius} plus the Fleija cloud. */
    public static NukeMK3Explosion schrabidiumMissile(Level level, double x, double y, double z, int range) {
        NukeMK3Explosion explosion = NukeMK3Explosion.fleija(level, x, y, z, range);
        if (!explosion.isRemoved()) {
            level.addFreshEntity(explosion);
            NukeBomb2Effects.cloud(level, NukeCloud.CloudType.FLEIJA, x, y, z, range);
        }
        return explosion;
    }

    /** {@code EntityMissileShuttle}: 20F ExplosionNT at resolution 64, no sound/particles, robin sound. */
    public static void shuttleMissile(Level level, double x, double y, double z) {
        ExplosionVNT vnt = new ExplosionVNT(level, x + 0.5D, y + 0.5D, z + 0.5D, 20F);
        vnt.setBlockAllocator(new BlockAllocatorStandard(64));
        vnt.setBlockProcessor(new BlockProcessorStandard());
        vnt.setEntityProcessor(new EntityProcessorStandard());
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.explode();
        HbmSounds.play(level, x, y, z, "weapon.robin_explosion", 4F,
                (1F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F);
    }

    /* ------------------------------------------------------------------ Spear */

    /**
     * {@code ExplosionNT(7.5F).addAttrib(NOHURT, NOPARTICLE, NODROP, NOSOUND, DIGAMMA/CIRCUIT)}: the
     * corner-ray block allocator clears blocks and replaces normal cubes with digamma ash or RBMK
     * digamma debris. No entity damage, drops, sound or particles.
     */
    public static void digammaBlast(Level level, double x, double y, double z, boolean circuit) {
        ExplosionVNT vnt = new ExplosionVNT(level, x, y, z, 7.5F);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor((explosion, lvl, ex, ey, ez, affected) -> {
            Block ash = DecoRegistration.ASH_DIGAMMA.get();
            Block fire = Rad2Registration.FIRE_DIGAMMA.get();
            Block pribris = RbmkStage3Registration.PRIBRIS_DIGAMMA.get();
            for (BlockPos pos : affected) {
                BlockState state = lvl.getBlockState(pos);
                if (state.isAir()) continue;
                boolean normalCube = state.isSolidRender(lvl, pos);
                lvl.removeBlock(pos, false);
                if (!normalCube) continue;
                if (circuit) {
                    if (pos.getX() % 3 == 0 && pos.getZ() % 3 == 0) {
                        lvl.setBlock(pos, pribris.defaultBlockState(), 3);
                    } else if ((pos.getX() % 3 == 0 || pos.getZ() % 3 == 0) && lvl.random.nextBoolean()) {
                        lvl.setBlock(pos, pribris.defaultBlockState(), 3);
                    } else {
                        lvl.setBlock(pos, ash.defaultBlockState(), 3);
                        if (lvl.random.nextInt(5) == 0 && lvl.getBlockState(pos.above()).isAir()) {
                            lvl.setBlock(pos.above(), fire.defaultBlockState(), 3);
                        }
                    }
                } else {
                    lvl.setBlock(pos, ash.defaultBlockState(), 3);
                    if (lvl.random.nextInt(5) == 0 && lvl.getBlockState(pos.above()).isAir()) {
                        lvl.setBlock(pos.above(), fire.defaultBlockState(), 3);
                    }
                }
            }
        });
        vnt.explode();
    }

    /* ------------------------------------------------------------------ gas/cloud effects */

    /** {@code ExplosionChaos.poison}: 2-block gas cloud, masks spend a filter point instead. */
    public static void poisonCloud(Level level, double x, double y, double z, double range) {
        List<LivingEntity> affected = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - range, y - range, z - range, x + range, y + range, z + range));
        Vec3 center = new Vec3(x, y, z);
        for (LivingEntity entity : affected) {
            if (entity.position().distanceTo(center) > range) continue;
            if (GasProtection.hasAllProtection(entity, HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING)) {
                ArmorUtil.damageGasMaskFilter(entity, 1);
            } else {
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 5 * 20, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 20, 2));
                entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 1 * 20, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 * 20, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30 * 20, 2));
            }
        }
    }

    /** {@code ExplosionChaos.pc}: pink cloud, 25 suit damage per piece plus 5 pc damage. */
    public static void pcCloud(Level level, double x, double y, double z, double range) {
        List<LivingEntity> affected = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - range, y - range, z - range, x + range, y + range, z + range));
        Vec3 center = new Vec3(x, y, z);
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (LivingEntity entity : affected) {
            if (entity.position().distanceTo(center) > range) continue;
            for (EquipmentSlot slot : slots) ArmorUtil.damageSuit(entity, slot, 25);
            entity.hurt(FxDamage.pc(level), 5F);
        }
    }

    /** {@code ExplosionChaos.c}: taint cloud, suit damage, hazmat check and 5 cloud damage. */
    public static void taintCloud(Level level, double x, double y, double z, double range) {
        List<LivingEntity> affected = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - range, y - range, z - range, x + range, y + range, z + range));
        Vec3 center = new Vec3(x, y, z);
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (LivingEntity entity : affected) {
            if (entity.position().distanceTo(center) > range) continue;
            for (EquipmentSlot slot : slots) ArmorUtil.damageSuit(entity, slot, 25);
            if (ArmorUtil.checkForHazmat(entity)) continue;
            entity.hurt(FxDamage.cloud(level), 5F);
        }
    }

    /** {@code ExplosionNukeGeneric.solinium}: grass-like blocks become dirt, plant/wood blocks are removed. */
    public static void solinium(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == Blocks.GRASS_BLOCK || block == Blocks.MYCELIUM
                || block == DecoRegistration.WASTE_EARTH.get() || block == DecoRegistration.WASTE_MYCELIUM.get()) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3);
            return;
        }
        if (block == Blocks.CACTUS || block == Blocks.SPONGE || block == Blocks.WET_SPONGE
                || block == Blocks.VINE || block == Blocks.MELON || block == Blocks.PUMPKIN
                || block == Blocks.CARVED_PUMPKIN || block == Blocks.JACK_O_LANTERN || block == Blocks.BAMBOO
                || block == Blocks.BROWN_MUSHROOM || block == Blocks.RED_MUSHROOM
                || block == Blocks.KELP || block == Blocks.KELP_PLANT || block == Blocks.SEAGRASS
                || block == Blocks.TALL_SEAGRASS || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
                || state.is(BlockTags.PLANKS) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.CROPS) || state.is(BlockTags.CORAL_BLOCKS) || state.is(BlockTags.CORALS)) {
            level.removeBlock(pos, false);
        }
    }

    /** {@code ExplosionNukeGeneric.waste}: the ellipsoid waste conversion. */
    public static void waste(Level level, int x, int y, int z, int radius) {
        int r = radius;
        int r2 = r * r;
        int r22 = r2 / 2;
        int span = Math.max(1, r22 / 5);
        for (int xx = -r; xx < r; xx++) {
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    if (yy2 + zz * zz >= r22 + level.random.nextInt(span)) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.isInWorldBounds(pos)) continue;
                    if (!level.getBlockState(pos).isAir()) wasteDest(level, pos);
                }
            }
        }
    }

    private static void wasteDest(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        Block wasteLog = DecoRegistration.WASTE_LOG.get();
        if (state.is(BlockTags.WOODEN_DOORS) || block == Blocks.IRON_DOOR) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (block == Blocks.GRASS_BLOCK) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
        } else if (block == Blocks.MYCELIUM) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_MYCELIUM.get().defaultBlockState());
        } else if (block == Blocks.SAND) {
            if (level.random.nextInt(20) == 1) level.setBlockAndUpdate(pos, RadiationBlocksRegistration.ORE.get().defaultBlockState());
        } else if (block == Blocks.RED_SAND) {
            if (level.random.nextInt(20) == 1) level.setBlockAndUpdate(pos, RadiationBlocksRegistration.RED_ORE.get().defaultBlockState());
        } else if (block == Blocks.CLAY) {
            level.setBlockAndUpdate(pos, Blocks.TERRACOTTA.defaultBlockState());
        } else if (block == Blocks.MOSSY_COBBLESTONE) {
            level.setBlockAndUpdate(pos, Blocks.COAL_ORE.defaultBlockState());
        } else if (block == Blocks.COAL_ORE) {
            int roll = level.random.nextInt(10);
            if (roll == 1 || roll == 2 || roll == 3) level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
            if (roll == 9) level.setBlockAndUpdate(pos, Blocks.EMERALD_ORE.defaultBlockState());
        } else if (state.is(BlockTags.LOGS)) {
            level.setBlockAndUpdate(pos, wasteLog.defaultBlockState());
        } else if (block instanceof HugeMushroomBlock) {
            if (allFaces(state)) level.setBlockAndUpdate(pos, wasteLog.defaultBlockState());
            else level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (state.getSoundType() == net.minecraft.world.level.block.SoundType.WOOD
                && state.isSolidRender(level, pos) && block != wasteLog) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_PLANKS.get().defaultBlockState());
        } else if (isHbm(block, "ore_uranium")) {
            replace(level, pos, level.random.nextInt(HbmConfig.schrabOreChance()) == 1
                    ? "ore_schrabidium" : "ore_uranium_scorched");
        } else if (isHbm(block, "ore_nether_uranium")) {
            replace(level, pos, level.random.nextInt(HbmConfig.schrabOreChance()) == 1
                    ? "ore_nether_schrabidium" : "ore_nether_uranium_scorched");
        } else if (isHbm(block, "ore_gneiss_uranium")) {
            replace(level, pos, level.random.nextInt(HbmConfig.schrabOreChance()) == 1
                    ? "ore_gneiss_schrabidium" : "ore_gneiss_uranium_scorched");
        }
    }

    private static boolean allFaces(BlockState state) {
        return state.hasProperty(BlockStateProperties.UP) && state.hasProperty(BlockStateProperties.DOWN)
                && state.getValue(BlockStateProperties.UP) && state.getValue(BlockStateProperties.DOWN)
                && state.getValue(BlockStateProperties.NORTH) && state.getValue(BlockStateProperties.EAST)
                && state.getValue(BlockStateProperties.SOUTH) && state.getValue(BlockStateProperties.WEST);
    }

    private static boolean isHbm(Block block, String id) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        return key != null && key.getNamespace().equals(HbmPort.MOD_ID) && key.getPath().equals(id);
    }

    private static void replace(Level level, BlockPos pos, String id) {
        Block target = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        if (target != null && target != Blocks.AIR) level.setBlockAndUpdate(pos, target.defaultBlockState());
    }

    /** {@code new ExplosionVNT(world, x, y, z, size)} with standard blocks and weapon smooth entities. */
    public static ExplosionVNT weaponExplosion(Level level, double x, double y, double z, float size,
            double nodeDist, float fixedDamage, int cloudCount, float cloudScale, float cloudSpeedMult) {
        ExplosionVNT vnt = new ExplosionVNT(level, x, y, z, size);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor(new BlockProcessorStandard());
        vnt.setEntityProcessor(new EntityProcessorCrossSmooth(nodeDist, fixedDamage));
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.setSFX(new ExplosionEffectWeapon(cloudCount, cloudScale, cloudSpeedMult));
        return vnt;
    }

    /** Same as {@link #weaponExplosion} with the fire mutator and a different weapon SFX. */
    public static ExplosionVNT fireballExplosion(Level level, double x, double y, double z, float size,
            double nodeDist, float fixedDamage, int cloudCount, float cloudScale, float cloudSpeedMult) {
        ExplosionVNT vnt = new ExplosionVNT(level, x, y, z, size);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor(new BlockProcessorStandard().withBlockEffect(new BlockMutatorFire()));
        vnt.setEntityProcessor(new EntityProcessorCrossSmooth(nodeDist, fixedDamage));
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.setSFX(new ExplosionEffectWeapon(cloudCount, cloudScale, cloudSpeedMult));
        return vnt;
    }
}
