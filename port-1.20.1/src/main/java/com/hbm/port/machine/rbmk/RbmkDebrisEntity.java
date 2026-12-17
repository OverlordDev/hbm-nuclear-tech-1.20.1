package com.hbm.port.machine.rbmk;

import com.hbm.port.radiation.RadiationRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityRBMKDebris}: the metal/fuel/graphite chunks thrown out of a melting RBMK.
 *
 * <p>Physics, sizes, lifetimes and the {@code PermaScrap} dial are the original values. Two
 * effects keep their original behaviour through the port's systems:</p>
 * <ul>
 *   <li>{@code FUEL} and {@code GRAPHITE} apply the radiation potion (amplifier 9 and 4,
 *       60 seconds) to every living entity in a 2.5 block cube each tick;</li>
 *   <li>{@code LID} ray-casts two ticks ahead and erases the 3x3x3 shell around the impact with
 *       the original {@code rn <= 1 || rand.nextInt(rn) == 0} rule.</li>
 * </ul>
 *
 * <p>Like the original, right clicking the debris picks it up as {@code debris_metal}, {@code debris_fuel},
 * {@code debris_graphite} or {@code rbmk_lid} when the player has room.</p>
 */
public class RbmkDebrisEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(RbmkDebrisEntity.class, EntityDataSerializers.INT);
    private static final double NEARBY_RADIATION = 2.5D;
    private static final int RADIATION_DURATION = 60 * 20;

    private float rot;
    private float lastRot;

    public RbmkDebrisEntity(EntityType<? extends RbmkDebrisEntity> type, Level level) {
        super(type, level);
    }

    public RbmkDebrisEntity(Level level, double x, double y, double z, RbmkDebrisType type) {
        this(RbmkStage3Registration.RBMK_DEBRIS_ENTITY.get(), level);
        this.setPos(x, y, z);
        this.setType(type);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, 0);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        RbmkDebrisType type = this.getDebrisType();
        return EntityDimensions.scalable(type.width, type.height);
    }

    public void setType(RbmkDebrisType type) {
        this.entityData.set(DATA_TYPE, type.ordinal());
        this.refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_TYPE.equals(key)) this.refreshDimensions();
    }

    public RbmkDebrisType getDebrisType() {
        return RbmkDebrisType.values()[Math.abs(this.entityData.get(DATA_TYPE)) % RbmkDebrisType.values().length];
    }

    /** {@code EntityRBMKDebris.getLifetime}. */
    public int getLifetime() {
        return this.getDebrisType().lifetime;
    }

    public float getRot() {
        return this.rot;
    }

    public float getLastRot() {
        return this.lastRot;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (this.getDebrisType() == RbmkDebrisType.LID && this.getDeltaMovement().y > 0D) {
                this.hitCeiling();
                if (this.isRemoved()) return;
            }

            if (this.getDebrisType() == RbmkDebrisType.FUEL || this.getDebrisType() == RbmkDebrisType.GRAPHITE) {
                int amplifier = this.getDebrisType() == RbmkDebrisType.FUEL ? 9 : 4;
                List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class,
                        this.getBoundingBox().inflate(NEARBY_RADIATION, NEARBY_RADIATION, NEARBY_RADIATION));
                for (LivingEntity entity : entities) {
                    entity.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(),
                            RADIATION_DURATION, amplifier));
                }
            }

            if (!RBMKDials.getPermaScrap(this.level()) && this.tickCount > this.getLifetime() + this.getId() % 50) {
                this.discard();
            }
        }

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

    /** {@code EntityRBMKDebris.interactFirst}: pick the debris up as its item. */
    @Override
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand) {
        if (this.level().isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        net.minecraft.world.item.ItemStack stack = switch (this.getDebrisType()) {
            case FUEL -> debrisItem("debris_fuel");
            case GRAPHITE -> debrisItem("debris_graphite");
            case LID -> new net.minecraft.world.item.ItemStack(RbmkItems.RBMK_LID.get());
            default -> debrisItem("debris_metal");
        };
        if (!stack.isEmpty() && player.getInventory().add(stack)) {
            this.discard();
            player.inventoryMenu.broadcastChanges();
        }
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    private static net.minecraft.world.item.ItemStack debrisItem(String id) {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation(com.hbm.port.HbmPort.MOD_ID, id));
        return item == null || item == net.minecraft.world.item.Items.AIR ? net.minecraft.world.item.ItemStack.EMPTY
                : new net.minecraft.world.item.ItemStack(item);
    }

    /** The original lid ray-cast and the 3x3x3 erase. */
    private void hitCeiling() {
        Vec3 motion = this.getDeltaMovement();
        Vec3 from = this.position();
        Vec3 to = from.add(motion.scale(2D));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.BLOCK) return;

        BlockPos center = hit.getBlockPos();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = -1; k <= 1; k++) {
                    int rn = Math.abs(i) + Math.abs(j) + Math.abs(k);
                    if (rn <= 1 || this.random.nextInt(rn) == 0) {
                        this.level().removeBlock(center.offset(i, j, k), false);
                    }
                }
            }
        }
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setType(RbmkDebrisType.values()[Math.abs(tag.getInt("debtype")) % RbmkDebrisType.values().length]);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("debtype", this.getDebrisType().ordinal());
    }
}
