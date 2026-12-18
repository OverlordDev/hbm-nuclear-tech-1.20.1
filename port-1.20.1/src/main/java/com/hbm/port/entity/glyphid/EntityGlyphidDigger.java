package com.hbm.port.entity.glyphid;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.hbm.port.block.deco.DecoRegistration;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidDigger}, tier 2 specialist.
 *
 * <p>Values: hitbox 1.75 x 1.0, scale 1.3, 50 health, speed 1.0, 10 attack damage,
 * {@code isArmorBroken = (amount * 0.25)^2}, {@code canDig()} always true, and the ground slam:
 * every 120 ticks, against a target within 30 blocks, it clears the original six block forward
 * corridor plus the eight rotated passes one block lower, but only blocks whose explosion
 * resistance is below the port's {@code concrete} block (140) and which have no block entity.</p>
 *
 * <p>Substitutions: the original throws {@code EntityRubble} projectiles that fly at the target;
 * the rubble entity is not ported, so the blocks are removed directly. The original's eight
 * rotation passes all reuse the same look vector because 1.7.10 {@code Vec3} is immutable and the
 * returned rotated vector is discarded; that is reproduced, so the passes are duplicates. The
 * dummy-block check has no equivalent because the port has no dummy blocks.</p>
 */
public class EntityGlyphidDigger extends EntityGlyphid {
    protected Entity lastTarget;
    protected double lastX;
    protected double lastY;
    protected double lastZ;
    public int timer = 0;

    public EntityGlyphidDigger(EntityType<? extends EntityGlyphidDigger> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getDigger().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getDigger().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getDigger().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 1.3D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getDigger();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.25, 2), 100);
    }

    @Override
    protected boolean canDig() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        Entity target = getTarget();
        if (target == null || !isAlive()) return;
        this.lastX = target.getX();
        this.lastY = target.getY();
        this.lastZ = target.getZ();
        if (--this.timer <= 0) {
            groundSlam();
            this.timer = 120;
        }
    }

    /** Mainly composed of the old power fist code, with some touch ups. */
    public void groundSlam() {
        Entity target = getTarget();
        if (this.level().isClientSide || !(target instanceof LivingEntity) || distanceTo(target) >= 30F) return;

        int length = 6;
        float part = -1F / 16F;
        int bugX = (int) getX();
        int bugY = (int) getY();
        int bugZ = (int) getZ();

        Vec3 look = getLookAngle();
        List<int[]> list = blockPosInPath(bugX, bugY, bugZ, length, look);
        for (int i = 0; i < 8; i++) {
            // The original discards the rotated vector, so all eight passes are identical.
            look.yRot(part);
            list.addAll(blockPosInPath(bugX, bugY - 1, bugZ, length, look));
        }

        double concrete = DecoRegistration.CONCRETE.get().getExplosionResistance();
        for (int[] pos : list) {
            BlockPos current = new BlockPos(pos[0], pos[1], pos[2]);
            BlockState state = this.level().getBlockState(current);
            if (state.isAir()) continue;
            if (state.getBlock().getExplosionResistance() >= concrete) continue;
            if (!state.isCollisionShapeFullBlock(this.level(), current)) continue;
            if (this.level().getBlockEntity(current) != null) continue;
            this.level().destroyBlock(current, false);
        }
    }

    /** {@code Library.getBlockPosInPath}: a straight horizontal walk of block positions. */
    public static List<int[]> blockPosInPath(int x, int y, int z, int length, Vec3 direction) {
        List<int[]> list = new ArrayList<>();
        for (int i = 0; i <= length; i++) {
            list.add(new int[] {(int) (x + direction.x * i), y, (int) (z + direction.z * i), i});
        }
        return list;
    }
}
