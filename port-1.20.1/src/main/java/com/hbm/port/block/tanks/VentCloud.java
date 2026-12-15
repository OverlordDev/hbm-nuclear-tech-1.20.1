package com.hbm.port.block.tanks;

import com.hbm.port.block.tanks.VentBlock.Kind;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class VentCloud extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(VentCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(VentCloud.class, EntityDataSerializers.INT);
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final String[] PIECES = {"boots", "legs", "plate", "helmet"};
    private static final Set<String> SUITS = Set.of("hazmat", "hazmat_red", "hazmat_grey", "schrabidium", "hazmat_paa",
            "liquidator", "euphemium", "rpa", "fau", "dns");

    VentCloud(EntityType<? extends VentCloud> type, Level level) { super(type, level); }

    VentCloud(Level level, BlockPos pos, Kind kind, Vec3 velocity) {
        this(TanksRegistration.FX.get(), level);
        setPos(Vec3.atLowerCornerOf(pos));
        entityData.set(KIND, kind.ordinal());
        entityData.set(LIFE, kind == Kind.CHLORINE ? 700 + random.nextInt(101) : 900 + random.nextInt(301));
        Vec3 jitter = new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1).normalize();
        float speed = (float) (random.nextDouble() + random.nextDouble() + 1) * .15F;
        setDeltaMovement(velocity.add(jitter.scale(speed * .4F).add(0, .1F, 0).scale(.1F)));
    }

    Kind kind() { return Kind.values()[entityData.get(KIND)]; }
    int lifetime() { return entityData.get(LIFE); }
    @Override protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(LIFE, 700);
    }
    @Override protected void readAdditionalSaveData(CompoundTag data) { }
    @Override protected void addAdditionalSaveData(CompoundTag data) { }

    @Override public void tick() {
        if (!level().isClientSide && random.nextInt(50) == 0) affect(new BlockPos((int) getX(), (int) getY(), (int) getZ()));
        if (tickCount >= lifetime()) discard();
        Vec3 motion = getDeltaMovement().scale(.76F);
        if (onGround()) motion = motion.multiply(.7F, 1, .7F);
        if (level().isRaining() && level().canSeeSky(blockPosition())) motion = motion.add(0, -.01, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 next = position().add(motion.scale(.25));
            BlockPos pos = new BlockPos((int) next.x, (int) next.y, (int) next.z);
            if (level().getBlockState(pos).isRedstoneConductor(level(), pos)) {
                if (!level().isClientSide && random.nextInt(5) != 0) discard();
                motion = Vec3.ZERO;
            } else setPos(next);
        }
        setDeltaMovement(motion);
    }

    void affect(BlockPos center) {
        Vec3 origin = Vec3.atLowerCornerOf(center);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(2))) {
            if (target.distanceToSqr(origin) > 4) continue;
            if (kind() == Kind.CHLORINE) {
                ChlorineGasBlock.poison(target, true);
                continue;
            }
            for (EquipmentSlot slot : ARMOR) target.getItemBySlot(slot).hurtAndBreak(25, target, e -> e.broadcastBreakEvent(slot));
            if (kind() == Kind.CLOUD && hazmat(target)) continue;
            ResourceLocation id = new ResourceLocation("hbm", kind() == Kind.PINK ? "pc" : "cloud");
            target.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id))), 5);
        }
    }

    private static boolean hazmat(LivingEntity target) {
        String suit = null;
        for (int i = 0; i < ARMOR.length; i++) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(target.getItemBySlot(ARMOR[i]).getItem());
            if (id == null || !id.getNamespace().equals("hbm")) return false;
            String part = "_" + PIECES[i];
            if (!id.getPath().contains(part)) return false;
            String name = id.getPath().replace(part, "");
            if (!SUITS.contains(name) || suit != null && !suit.equals(name)) return false;
            suit = name;
        }
        return true;
    }
}
