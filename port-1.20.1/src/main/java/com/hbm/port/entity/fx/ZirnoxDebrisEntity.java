package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.rbmk.RBMKDials;
import com.hbm.port.radiation.RadiationRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code EntityZirnoxDebris}: the six debris chunks thrown by a melting Zirnox. Sizes,
 * lifetimes, pick-up items, radiation (ELEMENT amplifier 7, GRAPHITE 4 for 60 seconds in a 2.5
 * cube) and the CONCRETE/EXCHANGER ceiling ray that erases the 3x3x3 shell with the original
 * {@code rn <= 1 || rand.nextInt(rn) == 0} rule are the original values.
 */
public class ZirnoxDebrisEntity extends net.minecraft.world.entity.Entity {
    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(ZirnoxDebrisEntity.class, EntityDataSerializers.INT);
    private static final double NEARBY_RADIATION = 2.5D;
    private static final int RADIATION_DURATION = 60 * 20;

    public enum DebrisType {
        BLANK(0.5F, 0.5F, 3 * 60 * 20, "debris_metal"),
        ELEMENT(0.75F, 0.5F, 10 * 60 * 20, "debris_element"),
        SHRAPNEL(0.5F, 0.5F, 15 * 60 * 20, "debris_shrapnel"),
        GRAPHITE(0.25F, 0.25F, 15 * 60 * 20, "debris_graphite"),
        CONCRETE(0.75F, 0.5F, 60 * 20, "debris_concrete"),
        EXCHANGER(1F, 0.5F, 60 * 20, "debris_exchanger");

        public final float width;
        public final float height;
        public final int lifetime;
        public final String itemId;

        DebrisType(float width, float height, int lifetime, String itemId) {
            this.width = width;
            this.height = height;
            this.lifetime = lifetime;
            this.itemId = itemId;
        }
    }

    private float rot;
    private float lastRot;

    public ZirnoxDebrisEntity(EntityType<? extends ZirnoxDebrisEntity> type, Level level) {
        super(type, level);
    }

    public ZirnoxDebrisEntity(Level level, double x, double y, double z, DebrisType type) {
        this(FxEntityRegistration.ZIRNOX_DEBRIS.get(), level);
        this.setPos(x, y, z);
        this.setType(type);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, 0);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        DebrisType type = this.getDebrisType();
        return EntityDimensions.scalable(type.width, type.height);
    }

    public void setType(DebrisType type) {
        this.entityData.set(DATA_TYPE, type.ordinal());
        this.refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_TYPE.equals(key)) this.refreshDimensions();
    }

    public DebrisType getDebrisType() {
        return DebrisType.values()[Math.abs(this.entityData.get(DATA_TYPE)) % DebrisType.values().length];
    }

    public float getRot() { return this.rot; }
    public float getLastRot() { return this.lastRot; }
    public int getLifetime() { return this.getDebrisType().lifetime; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, this.getDebrisType().itemId));
            if (item != null && item != Items.AIR) {
                if (player.getInventory().add(new ItemStack(item))) this.discard();
            }
            player.inventoryMenu.broadcastChanges();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if ((this.getDebrisType() == DebrisType.CONCRETE || this.getDebrisType() == DebrisType.EXCHANGER)
                    && this.getDeltaMovement().y > 0D) {
                this.hitCeiling();
                if (this.isRemoved()) return;
            }
            if (this.getDebrisType() == DebrisType.ELEMENT || this.getDebrisType() == DebrisType.GRAPHITE) {
                int amplifier = this.getDebrisType() == DebrisType.ELEMENT ? 7 : 4;
                List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class,
                        this.getBoundingBox().inflate(NEARBY_RADIATION, NEARBY_RADIATION, NEARBY_RADIATION));
                for (LivingEntity entity : entities) {
                    entity.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(),
                            RADIATION_DURATION, amplifier));
                }
            }
            if (!RBMKDials.getPermaScrap(this.level())
                    && this.tickCount > this.getLifetime() + this.getId() % 50) {
                this.discard();
                return;
            }
        }

        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        Vec3 motion = this.getDeltaMovement();
        this.setDeltaMovement(motion.x, motion.y - 0.04D, motion.z);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.lastRot = this.rot;
        if (this.onGround()) {
            motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.85D, motion.y * -0.5D, motion.z * 0.85D);
        } else {
            this.rot += 10F;
            if (this.rot >= 360F) {
                this.rot -= 360F;
                this.lastRot -= 360F;
            }
        }
    }

    private void hitCeiling() {
        Vec3 from = this.position();
        Vec3 to = from.add(this.getDeltaMovement().scale(2D));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos center = hit.getBlockPos();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) {
            int rn = Math.abs(i) + Math.abs(j) + Math.abs(k);
            if (rn <= 1 || this.random.nextInt(rn) == 0) {
                this.level().removeBlock(center.offset(i, j, k), false);
            }
        }
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("debtype", this.getDebrisType().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setType(DebrisType.values()[Math.abs(tag.getInt("debtype")) % DebrisType.values().length]);
    }
}
