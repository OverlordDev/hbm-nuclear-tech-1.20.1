package com.hbm.port.entity.mob2;

import com.hbm.port.entity.fx.BombletZetaEntity;
import com.hbm.port.entity.fx.FxEffects;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/**
 * Port of {@code EntityBomber} on top of {@code EntityPlaneBase}: the plane the airstrike designator calls in. It
 * spawns 100 (times two) blocks away from the target at 50 blocks of altitude, flies straight over it at a constant
 * height, drops its payload during the bombing window and leaves after 200 ticks. Shot down (50 health) it burns,
 * falls, and crashes with a 15 block explosion.
 *
 * <p>Types: 0 carpet bombing, 1 napalm, 2 chlorine, 3 agent orange, 4 atomic bomb, 5 VT stinger rockets (the original
 * drops nothing for these), 6 boxcars and 7 the cloud. The plane keeps its own chunk loaded with a short-lived
 * region ticket, like the original chunk loader ticket. The agent orange and cloud payloads are the deprecated
 * original particle clouds and are approximated with coloured dust particles.</p>
 */
public class EntityBomber extends Entity {
    private static final EntityDataAccessor<Float> DATA_HEALTH =
            SynchedEntityData.defineId(EntityBomber.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_STYLE =
            SynchedEntityData.defineId(EntityBomber.class, EntityDataSerializers.BYTE);
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("hbm_bomber", Comparator.comparingLong(ChunkPos::toLong), 20);
    public static final float MAX_HEALTH = 50F;

    public int timer = 200;
    public int bombStart = 75;
    public int bombStop = 125;
    public int bombRate = 3;
    public int type;

    public EntityBomber(EntityType<? extends EntityBomber> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_HEALTH, MAX_HEALTH);
        this.entityData.define(DATA_STYLE, (byte) 0);
    }

    public float getHealth() {
        return this.entityData.get(DATA_HEALTH);
    }

    public int getStyle() {
        return this.entityData.get(DATA_STYLE);
    }

    public void setStyle(int style) {
        this.entityData.set(DATA_STYLE, (byte) style);
    }

    @Override public boolean isPickable() { return this.getHealth() > 0F; }
    @Override public boolean isNoGravity() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 1_000_000D; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source) || this.level().isClientSide || this.isRemoved()) return false;
        float health = this.getHealth();
        if (health <= 0F) return true;
        health -= amount;
        this.entityData.set(DATA_HEALTH, health);
        if (health <= 0F) this.killPlane();
        return true;
    }

    /** {@code EntityPlaneBase.killPlane}. */
    protected void killPlane() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 3, 1D, 1D, 1D, 0D);
        }
        Mob2Hooks.tryPlay(this.level(), "entity.planeShotDown", this.getX(), this.getY(), this.getZ(), 25F, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        this.xRotO = this.getXRot();
        this.yRotO = this.getYRot();
        if (!(this.level() instanceof ServerLevel level)) return;

        Vec3 motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.rotation();

        if (this.getHealth() <= 0F) {
            this.setDeltaMovement(motion.x, motion.y - 0.025D, motion.z);
            for (int i = 0; i < 10; i++) {
                level.sendParticles(ParticleTypes.FLAME, this.getX() + this.random.nextGaussian() * 0.5D - motion.x * 2D,
                        this.getY() + this.random.nextGaussian() * 0.5D - motion.y * 2D,
                        this.getZ() + this.random.nextGaussian() * 0.5D - motion.z * 2D, 1, 0D, 0.1D, 0D, 0.02D);
            }
            BlockPos cell = BlockPos.containing(this.getX(), this.getY(), this.getZ());
            if (!level.getBlockState(cell).isAir() || this.getY() < level.getMinBuildHeight()) {
                this.discard();
                FxEffects.weaponExplosion(level, this.getX(), this.getY(), this.getZ(), 15F, 1D, 100F, 15, 3.5F, 1.25F)
                        .explode();
                Mob2Hooks.tryPlay(level, "entity.planeCrash", this.getX(), this.getY(), this.getZ(), 25F, 1F);
                return;
            }
        } else {
            this.setDeltaMovement(motion.x, 0D, motion.z);
        }

        if (this.tickCount > this.timer) {
            this.discard();
            return;
        }
        ChunkPos chunk = new ChunkPos(BlockPos.containing(this.getX(), this.getY(), this.getZ()));
        level.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);

        if (this.getHealth() > 0F && this.tickCount > this.bombStart && this.tickCount < this.bombStop
                && this.tickCount % this.bombRate == 0) {
            this.dropPayload(level);
        }
    }

    private void dropPayload(ServerLevel level) {
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();
        Vec3 motion = this.getDeltaMovement();
        switch (this.type) {
            case 3 -> {
                level.playSound(null, x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 5F,
                        2.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.8F);
                cloud(level, x, y - 1D, z, new Vector3f(1F, 0.55F, 0.1F), 10, 0.5D);
            }
            case 5 -> { }
            case 6 -> {
                Mob2Hooks.tryPlay(level, "weapon.missileTakeOff", x, y, z, 10F, 0.9F + this.random.nextFloat() * 0.2F);
                EntityBoxcar rocket = new EntityBoxcar(Mob2Registration.BOXCAR.get(), level);
                rocket.setPos(x + this.random.nextDouble() - 0.5D, y - this.random.nextDouble(),
                        z + this.random.nextDouble() - 0.5D);
                level.addFreshEntity(rocket);
            }
            case 7 -> {
                level.playSound(null, x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 5F,
                        2.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.8F);
                int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                        (int) x, (int) z);
                cloud(level, x, ground + 2D, z, new Vector3f(1F, 0.4F, 0.8F), 10, 1D);
            }
            default -> {
                Mob2Hooks.tryPlay(level, "entity.bombWhistle", x, y, z, 10F, 0.9F + this.random.nextFloat() * 0.2F);
                BombletZetaEntity zeta = new BombletZetaEntity(level, this.type);
                zeta.setPos(x + this.random.nextDouble() - 0.5D, y - this.random.nextDouble(),
                        z + this.random.nextDouble() - 0.5D);
                if (this.type == 0) {
                    zeta.setDeltaMovement(motion.x + this.random.nextGaussian() * 0.15D, 0D,
                            motion.z + this.random.nextGaussian() * 0.15D);
                } else {
                    zeta.setDeltaMovement(motion.x, 0D, motion.z);
                }
                zeta.rotation();
                level.addFreshEntity(zeta);
            }
        }
    }

    private static void cloud(ServerLevel level, double x, double y, double z, Vector3f color, int count, double speed) {
        level.sendParticles(new DustParticleOptions(color, 3F), x, y, z, count, speed, speed, speed, 0.05D);
    }

    /** {@code EntityPlaneBase.rotation}: yaw from the horizontal heading, pitch from the climb. */
    protected void rotation() {
        Vec3 motion = this.getDeltaMovement();
        float horizontal = (float) Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI) - 90F);
    }

    /** {@code EntityBomber.fac}: place the plane 100 (times two) blocks from the target and send it over it. */
    public void fac(double x, double y, double z) {
        double dx = this.random.nextDouble() - 0.5D;
        double dz = this.random.nextDouble() - 0.5D;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-6D) { dx = 1D; dz = 0D; length = 1D; }
        double speed = 2D;
        dx = dx / length * speed;
        dz = dz / length * speed;

        this.setPos(x - dx * 100D, y + 50D, z - dz * 100D);
        this.setDeltaMovement(dx, 0D, dz);
        this.rotation();
        this.xRotO = this.getXRot();
        this.yRotO = this.getYRot();

        int style = 1;
        switch (this.random.nextInt(7)) {
            case 0, 1 -> style = 1;
            case 2, 3 -> style = 2;
            case 4 -> style = 5;
            case 5 -> style = 6;
            case 6 -> style = 7;
            default -> { }
        }
        if (this.random.nextInt(100) == 0) {
            style = switch (this.random.nextInt(4)) {
                case 0 -> 0;
                case 1 -> 3;
                case 2 -> 4;
                default -> 8;
            };
        }
        this.setStyle(style);
    }

    /** The eight {@code statFac*} factories, selected by the designator's subtype. */
    public static EntityBomber statFac(Level level, int type, double x, double y, double z) {
        EntityBomber bomber = new EntityBomber(Mob2Registration.BOMBER.get(), level);
        bomber.timer = 200;
        switch (type) {
            case 1 -> { bomber.bombStart = 50; bomber.bombStop = 100; bomber.bombRate = 5; }
            case 2 -> { bomber.bombStart = 50; bomber.bombStop = 100; bomber.bombRate = 4; }
            case 3 -> { bomber.bombStart = 75; bomber.bombStop = 125; bomber.bombRate = 1; }
            case 4 -> { bomber.bombStart = 60; bomber.bombStop = 70; bomber.bombRate = 65; }
            case 5, 6 -> { bomber.bombStart = 50; bomber.bombStop = 150; bomber.bombRate = 10; }
            case 7 -> { bomber.bombStart = 75; bomber.bombStop = 125; bomber.bombRate = 1; }
            default -> { type = 0; bomber.bombStart = 50; bomber.bombStop = 100; bomber.bombRate = 2; }
        }
        bomber.fac(x, y, z);
        bomber.type = type;
        if (type == 4) {
            int style = switch (bomber.random.nextInt(3)) { case 0 -> 5; case 1 -> 6; default -> 7; };
            if (bomber.random.nextInt(100) == 0) style = 8;
            bomber.setStyle(style);
        } else if (type == 5) {
            bomber.setStyle(4);
        } else if (type == 6 || type == 7) {
            bomber.setStyle(6);
        }
        return bomber;
    }

    /**
     * {@code WorldUtil.loadAndSpawnEntityInWorld}: the plane starts hundreds of blocks from the player, so its chunk is
     * loaded and held before it is added.
     */
    public void spawn(ServerLevel level) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(this.getX(), this.getY(), this.getZ()));
        level.getChunk(chunk.x, chunk.z);
        level.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);
        level.addFreshEntity(this);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.bombStart = tag.getInt("bombStart");
        this.bombStop = tag.getInt("bombStop");
        this.bombRate = Math.max(1, tag.getInt("bombRate"));
        this.type = tag.getInt("type");
        this.timer = tag.contains("timer") ? tag.getInt("timer") : 200;
        this.tickCount = tag.getInt("ticksExisted");
        this.entityData.set(DATA_HEALTH, tag.contains("health") ? tag.getFloat("health") : MAX_HEALTH);
        this.setStyle(tag.getByte("style"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("bombStart", this.bombStart);
        tag.putInt("bombStop", this.bombStop);
        tag.putInt("bombRate", this.bombRate);
        tag.putInt("type", this.type);
        tag.putInt("timer", this.timer);
        tag.putInt("ticksExisted", this.tickCount);
        tag.putFloat("health", this.getHealth());
        tag.putByte("style", (byte) this.getStyle());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
