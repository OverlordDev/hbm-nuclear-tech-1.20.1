package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.entity.projectile.EntityRubble}, the flying debris chunk.
 *
 * <p>Original values kept: 0.25 x 0.25 hitbox (on the type, from {@code EntityThrowableNT}),
 * gravity 0.03 (the throwable default), the stored block id and metadata (data watcher 16/17,
 * here two synced ints), 15 damage through {@code ModDamageSource.rubble} on an entity hit, the
 * {@code block.debris} sound at volume 1.5 pitch 1.0, and removal on impact only after more
 * than 2 ticks existed. The particle burst packet has no ported equivalent and is dropped;
 * {@code getAirDrag() == 1} (no drag) is approximated by the vanilla throwable drag.</p>
 *
 * <p>Metadata has no 1.20.1 meaning: {@link #setBlock(Block, int)} stores it like the original,
 * {@link #blockState()} resolves the block's default state and the meta is only carried in NBT
 * and the synced data for the renderer fallback decision. Call sites that spawn rubble
 * (jungle traps, the digger slam) belong to their own slices and are not rewired here.</p>
 */
public class EntityRubble extends ThrowableProjectile {
    /** {@code ModDamageSource.rubble}: data/hbm/damage_type/rubble.json. */
    public static final ResourceKey<DamageType> RUBBLE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "rubble"));
    /** {@code byte b0 = 15} of {@code onImpact}. */
    public static final float HIT_DAMAGE = 15F;

    private static final EntityDataAccessor<Integer> DATA_BLOCK =
            SynchedEntityData.defineId(EntityRubble.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_META =
            SynchedEntityData.defineId(EntityRubble.class, EntityDataSerializers.INT);

    public EntityRubble(EntityType<? extends EntityRubble> type, Level level) {
        super(type, level);
    }

    public EntityRubble(EntityType<? extends EntityRubble> type, Level level, double x, double y, double z) {
        super(type, x, y, z, level);
    }

    public EntityRubble(EntityType<? extends EntityRubble> type, Level level, LivingEntity shooter) {
        super(type, shooter, level);
    }

    /** {@code setMetaBasedOnBlock}: the numeric block id becomes the registry id. */
    public void setBlock(Block block, int meta) {
        this.entityData.set(DATA_BLOCK, BuiltInRegistries.BLOCK.getId(block), true);
        this.entityData.set(DATA_META, meta, true);
    }

    public Block block() {
        return BuiltInRegistries.BLOCK.byId(this.entityData.get(DATA_BLOCK));
    }

    public int meta() {
        return this.entityData.get(DATA_META);
    }

    /** The rubble block's default state (metadata is carried but has no 1.20.1 state). */
    public net.minecraft.world.level.block.state.BlockState blockState() {
        Block block = block();
        return block == null ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()
                : block.defaultBlockState();
    }

    /** {@code ModDamageSource.rubble} as a data-driven damage source. */
    public DamageSource rubbleDamage() {
        Holder<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(RUBBLE);
        return new DamageSource(holder, this, this);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (result instanceof EntityHitResult entityHit && entityHit.getEntity() != null) {
            entityHit.getEntity().hurt(rubbleDamage(), HIT_DAMAGE);
        }
        if (this.tickCount > 2) {
            discard();
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "block.debris", 1.5F, 1.0F);
        }
    }

    /** Block hits use the same age gate as entity hits (the original checks both mop kinds). */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.tickCount > 2) {
            discard();
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "block.debris", 1.5F, 1.0F);
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BLOCK, 0);
        this.entityData.define(DATA_META, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("block", this.entityData.get(DATA_BLOCK));
        tag.putInt("meta", this.entityData.get(DATA_META));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BLOCK, tag.getInt("block"));
        this.entityData.set(DATA_META, tag.getInt("meta"));
    }
}
