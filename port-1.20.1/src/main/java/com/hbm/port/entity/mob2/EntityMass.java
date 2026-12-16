package com.hbm.port.entity.mob2;

import com.hbm.port.armor.DamageResistanceHandler;
import com.hbm.port.armor.IResistanceProvider;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityMass}, the 3 x 3 x 3 no-clip sphere of machinery that
 * patrols in a 50 block box around its spawn, breaks every block in a 3 x 3 x 3 cube around
 * {@code y + 1.5} every 10 ticks, homes on visible players within 150 blocks every 20 ticks,
 * kills any living entity it touches with 1000 absolute {@code blender} (turbofan) damage,
 * ignores all damage (a player hit removes it as the original's debug branch), and emits the
 * mass scream, assembler strike and crate break sounds. Its DT/DR provider is 10000 / 5.</p>
 *
 * <p>The original client particle bursts are omitted; the 250 fragments are the original random
 * model pieces rendered by {@code RenderMass}.</p>
 */
public class EntityMass extends PathfinderMob implements Enemy, IResistanceProvider {
    public int homeX;
    public int homeY = -1;
    public int homeZ;
    public int moveTimer;
    public Direction moveDir;
    public final List<MassFragment> frags = new ArrayList<>();

    public EntityMass(EntityType<? extends EntityMass> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        Random random = new Random(level.random.nextLong());
        for (int i = 0; i < 250; i++) {
            MassFragmentType fragType = MassFragmentType.values()[random.nextInt(MassFragmentType.values().length)];
            this.frags.add(new MassFragment(fragType, random));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("homeX", this.homeX);
        tag.putInt("homeY", this.homeY);
        tag.putInt("homeZ", this.homeZ);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("homeY")) {
            this.homeX = tag.getInt("homeX");
            this.homeY = tag.getInt("homeY");
            this.homeZ = tag.getInt("homeZ");
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void push(double x, double y, double z) { }

    @Override
    public void travel(Vec3 input) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player && !this.level().isClientSide()) this.discard();
        return false;
    }

    @Override
    public float[] getCurrentDTDR(DamageSource damage, float amount, float pierceDT, float pierce) {
        return new float[]{10_000F, 5F};
    }

    @Override
    public void onDamageDealt(DamageSource damage, float amount) { }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            for (MassFragment frag : this.frags) frag.updateMovement();
        } else {
            updateTarget();
            if (this.getTarget() != null) {
                LivingEntity target = this.getTarget();
                Vec3 vec = new Vec3(target.getX() - this.getX(), target.getY() - this.getY(),
                        target.getZ() - this.getZ());
                if (vec.length() > 1.0D) {
                    vec = vec.normalize().scale(0.25D);
                    this.setDeltaMovement(vec);
                }
            } else {
                patrol();
            }
            if ((this.tickCount + this.getId()) % 10 == 0) {
                int x = Mth.floor(this.getX());
                int y = Mth.floor(this.getY() + 1.5D);
                int z = Mth.floor(this.getZ());
                for (int i = x - 1; i <= x + 1; i++) {
                    for (int j = y - 1; j <= y + 1; j++) {
                        for (int k = z - 1; k <= z + 1; k++) {
                            if (j > 0 && !this.level().getBlockState(new BlockPos(i, j, k)).isAir()) {
                                this.level().destroyBlock(new BlockPos(i, j, k), false);
                            }
                        }
                    }
                }
            }
            contactDamage();
        }
        if ((this.tickCount + this.getId()) % 100 == 0) {
            Mob2Hooks.tryPlay(this.level(), "entity.massScream", getX(), getY(), getZ(), 10.0F, 1.0F);
        }
        if (this.random.nextInt(2) == 0) {
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "block.assemblerStrike", 1.0F,
                    0.5F + this.random.nextFloat() * 0.25F);
        }
        if (this.random.nextInt(20) == 0) {
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "block.crateBreak", 1.0F,
                    0.5F + this.random.nextFloat() * 0.25F);
        }
        super.tick();
    }

    private void updateTarget() {
        LivingEntity target = this.getTarget();
        if (target != null) {
            if (this.distanceToSqr(target) > 150.0D * 150.0D) this.setTarget(null);
            if (!target.isAlive()) this.setTarget(null);
        }
        if (this.tickCount % 20 == 0 && this.getTarget() == null) {
            List<Player> players = this.level().getEntitiesOfClass(Player.class,
                    this.getBoundingBox().inflate(150.0D));
            for (Player player : players) {
                if (this.hasLineOfSight(player)) {
                    this.setTarget(player);
                    break;
                }
            }
        }
    }

    private void patrol() {
        this.moveTimer--;
        if (this.moveTimer <= 0) {
            Direction newDir = Direction.from3DDataValue(this.random.nextInt(6));
            if (this.moveDir == null || newDir != this.moveDir.getOpposite()) {
                this.moveDir = newDir;
                this.moveTimer = 100 + this.random.nextInt(200);
            }
            int height = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mth.floor(this.getX()), Mth.floor(this.getZ()));
            if (this.random.nextInt(3) == 0 && height < this.getY() - 2.0D) {
                this.moveDir = Direction.DOWN;
            }
        }
        if (this.homeY < 0) {
            this.homeX = Mth.floor(this.getX());
            this.homeY = Mth.floor(this.getY());
            this.homeZ = Mth.floor(this.getZ());
        }
        int range = 50;
        if (this.getY() > this.homeY + range) this.moveDir = Direction.DOWN;
        else if (this.getY() < this.homeY - range) this.moveDir = Direction.UP;
        else if (this.getX() > this.homeX + range) this.moveDir = Direction.WEST;
        else if (this.getX() < this.homeX - range) this.moveDir = Direction.EAST;
        else if (this.getZ() > this.homeZ + range) this.moveDir = Direction.NORTH;
        else if (this.getZ() < this.homeZ - range) this.moveDir = Direction.SOUTH;
        if (this.getY() < 0.0D) this.moveDir = Direction.UP;
        if (this.moveDir == null) this.moveDir = Direction.DOWN;
        this.setDeltaMovement(this.moveDir.getStepX() * 0.2D, this.moveDir.getStepY() * 0.2D,
                this.moveDir.getStepZ() * 0.2D);
    }

    private void contactDamage() {
        if (!(this.level() instanceof ServerLevel)) return;
        DamageSource source = Mob2Hooks.source(this.level(), Mob2Hooks.TURBOFAN);
        AABB box = this.getBoundingBox();
        for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (living == this || !living.isAlive()) continue;
            DamageResistanceHandler.attackFromNT(living, source, 1000.0F, 1000.0F, 2.0F);
            if (!living.isAlive()) {
                this.level().playSound(null, living.getX(), living.getY(), living.getZ(),
                        SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 2.0F,
                        0.95F + living.getRandom().nextFloat() * 0.2F);
            }
        }
    }

    public static class MassFragment {
        public MassFragmentType type;
        public double posX;
        public double posY;
        public double posZ;
        public double prevX;
        public double prevY;
        public double prevZ;
        public double targetX;
        public double targetY;
        public double targetZ;
        public Random rand;
        public double yaw;
        public double pitch;
        public double roll;
        public double prevYaw;
        public double prevPitch;
        public double prevRoll;
        public double yawSpeed;
        public double pitchSpeed;
        public double rollSpeed;
        public static final double SPEED = 0.05D;
        public static final double LIMIT = 1.25D;

        public MassFragment(MassFragmentType type, Random rand) {
            this.type = type;
            this.rand = rand;
            setDefaultPos(rand);
        }

        public MassFragment setPos(double x, double y, double z) {
            this.posX = this.prevX = this.targetX = x;
            this.posY = this.prevY = this.targetY = y;
            this.posZ = this.prevZ = this.targetZ = z;
            return this;
        }

        public MassFragment setDefaultPos(Random rand) {
            double x = rand.nextDouble() * LIMIT * 2 - LIMIT;
            double y = rand.nextDouble() * LIMIT * 2 - LIMIT;
            double z = rand.nextDouble() * LIMIT * 2 - LIMIT;
            if (rand.nextInt(3) != 0) {
                if (rand.nextInt(3) == 0) x = 1.0D;
                else if (rand.nextBoolean()) y = 1.0D;
                else z = 1.0D;
                if (rand.nextBoolean()) {
                    x *= -1;
                    y *= -1;
                    z *= -1;
                }
            }
            return setPos(x, y, z);
        }

        public void updateMovement() {
            this.prevX = this.posX;
            this.prevY = this.posY;
            this.prevZ = this.posZ;
            this.prevYaw = this.yaw;
            this.prevPitch = this.pitch;
            this.prevRoll = this.roll;
            if (Math.abs(this.posX - this.targetX) < SPEED && Math.abs(this.posY - this.targetY) < SPEED
                    && Math.abs(this.posZ - this.targetZ) < SPEED) {
                if (this.rand.nextInt(3) == 0) {
                    this.targetX = this.rand.nextDouble() * LIMIT * 2 - LIMIT;
                } else if (this.rand.nextBoolean()) {
                    this.targetY = this.rand.nextDouble() * LIMIT * 2 - LIMIT;
                } else {
                    this.targetZ = this.rand.nextDouble() * LIMIT * 2 - LIMIT;
                }
            } else {
                if (Math.abs(this.posX - this.targetX) >= SPEED) this.posX += this.posX < this.targetX ? SPEED : -SPEED;
                if (Math.abs(this.posY - this.targetY) >= SPEED) this.posY += this.posY < this.targetY ? SPEED : -SPEED;
                if (Math.abs(this.posZ - this.targetZ) >= SPEED) this.posZ += this.posZ < this.targetZ ? SPEED : -SPEED;
            }
            double speedVariation = 5.0D;
            if (this.rand.nextInt(20) == 0) this.yawSpeed += this.rand.nextGaussian() * speedVariation;
            if (this.rand.nextInt(20) == 0) this.pitchSpeed += this.rand.nextGaussian() * speedVariation;
            if (this.rand.nextInt(20) == 0) this.rollSpeed += this.rand.nextGaussian() * speedVariation;
            double limit = 15.0D;
            this.yawSpeed = Mth.clamp(this.yawSpeed, -limit, limit);
            this.pitchSpeed = Mth.clamp(this.pitchSpeed, -limit, limit);
            this.rollSpeed = Mth.clamp(this.rollSpeed, -limit, limit);
            this.yaw += this.yawSpeed;
            this.pitch += this.pitchSpeed;
            this.roll += this.rollSpeed;
            if (this.yaw >= 360.0D) { this.yaw -= 360.0D; this.prevYaw -= 360.0D; }
            if (this.yaw < 0.0D) { this.yaw += 360.0D; this.prevYaw += 360.0D; }
            if (this.pitch >= 360.0D) { this.pitch -= 360.0D; this.prevPitch -= 360.0D; }
            if (this.pitch < 0.0D) { this.pitch += 360.0D; this.prevPitch += 360.0D; }
            if (this.roll >= 360.0D) { this.roll -= 360.0D; this.prevRoll -= 360.0D; }
            if (this.roll < 0.0D) { this.roll += 360.0D; this.prevRoll += 360.0D; }
        }
    }

    public enum MassFragmentType {
        GEAR("Gear"), BEAM("Beam"), PANEL("Panel"), BAR("Bar"), ANGLE("Angle"), PIPE("Pipe"), DRILL("Drill");

        public final String model;

        MassFragmentType(String model) {
            this.model = model;
        }
    }
}
