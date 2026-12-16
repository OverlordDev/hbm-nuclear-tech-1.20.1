package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.EntityRubble;
import com.hbm.port.entity.mob.MobRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code EntityBlackHole}: synced float size (default 0.5), {@code breaksBlocks} flag,
 * per-tick radial digging at {@code ceil(size * 15)} depth spawning {@link EntityRubble}, and the
 * original pull/pull-rotate/damage-1000/antimatter-explosion entity loop. Vortex, RagingVortex
 * and Quasar subclass it with their size-change traits.
 */
public class BlackHoleEntity extends Entity {
    protected static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(BlackHoleEntity.class, EntityDataSerializers.FLOAT);

    public boolean breaksBlocks = true;

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level, float size) {
        this(type, level);
        this.setHoleSize(size);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SIZE, 0.5F);
    }

    public float getHoleSize() { return this.entityData.get(DATA_SIZE); }
    public void setHoleSize(float size) { this.entityData.set(DATA_SIZE, size); }
    public BlackHoleEntity noBreak() { this.breaksBlocks = false; return this; }

    @Override
    public void tick() {
        super.tick();
        float size = this.getHoleSize();

        if (!this.level().isClientSide && this.breaksBlocks) {
            for (int k = 0; k < size * 2F; k++) {
                double phi = this.random.nextDouble() * (Math.PI * 2D);
                double costheta = this.random.nextDouble() * 2D - 1D;
                double theta = Math.acos(costheta);
                double dx = Math.sin(theta) * Math.cos(phi);
                double dy = Math.sin(theta) * Math.sin(phi);
                double dz = Math.cos(theta);
                int length = (int) Math.ceil(size * 15F);
                for (int i = 0; i < length; i++) {
                    int x0 = (int) (this.getX() + dx * i);
                    int y0 = (int) (this.getY() + dy * i);
                    int z0 = (int) (this.getZ() + dz * i);
                    BlockPos pos = new BlockPos(x0, y0, z0);
                    BlockState state = this.level().getBlockState(pos);
                    if (state.liquid()) {
                        this.level().removeBlock(pos, false);
                        state = this.level().getBlockState(pos);
                    }
                    if (!state.isAir()) {
                        EntityRubble rubble = new EntityRubble(MobRegistration.RUBBLE.get(), this.level(),
                                x0 + 0.5D, y0, z0 + 0.5D);
                        rubble.setBlock(state.getBlock(), 0);
                        this.level().addFreshEntity(rubble);
                        this.level().removeBlock(pos, false);
                        break;
                    }
                }
            }
        }

        double range = size * 15D;
        AABB box = new AABB(this.getX() - range, this.getY() - range, this.getZ() - range,
                this.getX() + range, this.getY() + range, this.getZ() + range);
        for (Entity e : this.level().getEntities(this, box)) {
            if (e instanceof Player player && player.isCreative()) continue;

            if (e instanceof FallingBlockEntity falling && !this.level().isClientSide && e.tickCount > 1) {
                double x = e.getX(), y = e.getY(), z = e.getZ();
                BlockState block = falling.getBlockState();
                Vec3 motion = e.getDeltaMovement();
                e.discard();
                EntityRubble rubble = new EntityRubble(MobRegistration.RUBBLE.get(), this.level(), x, y, z);
                rubble.setBlock(block.getBlock(), 0);
                rubble.setDeltaMovement(motion);
                this.level().addFreshEntity(rubble);
                continue;
            }

            Vec3 vec = new Vec3(this.getX() - e.getX(), this.getY() - e.getY(), this.getZ() - e.getZ());
            double dist = vec.length();
            if (dist > range) continue;
            if (dist > 1.0E-6D) vec = vec.scale(1D / dist);
            if (!(e instanceof ItemEntity)) {
                double angle = Math.toRadians(15D);
                double cos = Math.cos(angle), sin = Math.sin(angle);
                vec = new Vec3(vec.x * cos + vec.z * sin, vec.y, vec.z * cos - vec.x * sin);
            }
            double speed = 0.1D;
            e.setDeltaMovement(e.getDeltaMovement().add(vec.x * speed, vec.y * speed * 2D, vec.z * speed));
            e.hurtMarked = true;

            if (e instanceof BlackHoleEntity) continue;

            if (dist < size * 1.5D) {
                if (!e.isInvulnerableTo(FxDamage.blackhole(this.level()))) {
                    e.hurt(FxDamage.blackhole(this.level()), 1000F);
                } else {
                    e.hurt(this.level().damageSources().generic(), 1000F);
                }
                if (!(e instanceof LivingEntity)) e.discard();

                if (!this.level().isClientSide && e instanceof ItemEntity item) {
                    ItemStack stack = item.getItem();
                    if (isHbmItem(stack, "pellet_antimatter") || stack.is(portItem("flame_pony"))) {
                        this.discard();
                        this.level().explode(null, this.getX(), this.getY(), this.getZ(), 5F, true,
                                Level.ExplosionInteraction.TNT);
                        return;
                    }
                }
            }
        }

        Vec3 motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.setDeltaMovement(motion.x * 0.99D, motion.y * 0.99D, motion.z * 0.99D);
    }

    private static boolean isHbmItem(ItemStack stack, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals(HbmPort.MOD_ID) && key.getPath().equals(id);
    }

    private static net.minecraft.world.item.Item portItem(String id) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null ? Items.AIR : item;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("size", this.getHoleSize());
        tag.putBoolean("breaksBlocks", this.breaksBlocks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setHoleSize(tag.getFloat("size"));
        this.breaksBlocks = tag.getBoolean("breaksBlocks");
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this); }
}
