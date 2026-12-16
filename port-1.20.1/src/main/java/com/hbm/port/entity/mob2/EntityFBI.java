package com.hbm.port.entity.mob2;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityFBI}.
 *
 * <p>Original values kept: 0.6 x 1.8 hitbox, fire immunity, 0.3 speed, 0.5 knockback resistance,
 * armor rating 20, door opening, random revolver/SPAS-12 main hand, one-in-five security armor and
 * the non-overworld glass helmet + PaA suit override, full potion immunity (which fits a M65 gas
 * mask if the head slot is empty), immunity to FBI-fired projectiles and to oxygenSuffocation /
 * thermal damage while the glass helmet is worn, never despawning, the 128 block target scan,
 * the 40 tick 2 block raid reach that destroys the listed doors, trapdoors, chests and machines
 * without drops, and igniting items within 1.5 blocks for 10 ticks.</p>
 *
 * <p>Substitutions: the partial path-finding util becomes a direct navigation move to the target;
 * breaking uses the port's block collider raycast and block hit sounds; the ranged attack goal is
 * kept with its original empty {@code attackEntityWithRangedAttack} (the original never fired).</p>
 */
public class EntityFBI extends Monster implements RangedAttackMob {
    public static final int RAID_ATTACK_DELAY = 40;
    public static final double RAID_ATTACK_REACH = 2.0D;
    private static final Set<String> DESTROYABLE_IDS = Set.of("machine_press", "machine_epress",
            "machine_chemical_plant", "machine_chemical_factory", "machine_crystallizer",
            "machine_industrial_turbine", "machine_chungus", "machine_purex", "crate_iron",
            "crate_steel", "machine_diesel", "machine_rtg", "machine_cyclotron");

    public EntityFBI(EntityType<? extends EntityFBI> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ARMOR, 20.0D);
    }

    public static boolean checkFbiSpawnRules(EntityType<EntityFBI> type, ServerLevelAccessor level,
            MobSpawnType spawnType, BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BreakingGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 20, 25.0F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        // Empty in the original EntityFBI as well.
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof EntityFBI) return false;
        ItemStack helmet = this.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.is(Items.GLASS)) {
            String msg = source.getMsgId();
            if ("oxygenSuffocation".equals(msg) || "thermal".equals(msg)) return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (this.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            var mask = Mob2Hooks.item("gas_mask_m65");
            if (mask != null) this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(mask));
        }
        return false;
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, MobSpawnType spawnType,
            net.minecraft.world.entity.SpawnGroupData data, net.minecraft.nbt.CompoundTag tag) {
        addRandomArmor();
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    /** {@code addRandomArmor}: gun, 1/5 security armor, non-overworld glass helmet + PaA suit. */
    public void addRandomArmor() {
        if (this.level() == null) return;
        int equip = this.random.nextInt(2);
        String gun = equip == 0 ? "gun_heavy_revolver" : "gun_spas12";
        var gunItem = Mob2Hooks.item(gun);
        if (gunItem != null) this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(gunItem));
        if (this.random.nextInt(5) == 0) {
            equipArmor("security_helmet", "security_plate", "security_legs", "security_boots");
        }
        if (this.level().dimension() != Level.OVERWORLD) {
            this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Blocks.GLASS));
            equipArmor("paa_helmet", "paa_plate", "paa_legs", "paa_boots");
            // The original used paa_*; the port's PaA set is registered under hazmat_paa_*.
            this.setItemSlot(EquipmentSlot.CHEST, armorOrVariant("paa_plate", "hazmat_paa_plate"));
            this.setItemSlot(EquipmentSlot.LEGS, armorOrVariant("paa_legs", "hazmat_paa_legs"));
            this.setItemSlot(EquipmentSlot.FEET, armorOrVariant("paa_boots", "hazmat_paa_boots"));
        }
    }

    private ItemStack armorOrVariant(String id, String alternative) {
        var item = Mob2Hooks.item(id);
        if (item == null) item = Mob2Hooks.item(alternative);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private void equipArmor(String helmet, String chest, String legs, String boots) {
        put(EquipmentSlot.HEAD, helmet);
        put(EquipmentSlot.CHEST, chest);
        put(EquipmentSlot.LEGS, legs);
        put(EquipmentSlot.FEET, boots);
    }

    private void put(EquipmentSlot slot, String id) {
        var item = Mob2Hooks.item(id);
        if (item != null) this.setItemSlot(slot, new ItemStack(item));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.getTarget() == null) {
            Player player = this.level().getNearestPlayer(this, 128.0D);
            if (player != null && !player.isCreative() && !player.isSpectator()) this.setTarget(player);
        } else if (this.getTarget().isAlive()) {
            this.getNavigation().moveTo(this.getTarget(), 1.0D);
        }
        if (this.isAlive()) {
            if (this.tickCount % RAID_ATTACK_DELAY == 0) raidBreakOnce();
            AABB box = this.getBoundingBox().inflate(1.5D);
            for (ItemEntity item : this.level().getEntitiesOfClass(ItemEntity.class, box)) {
                item.setSecondsOnFire(10);
            }
        }
    }

    /** {@code onLivingUpdate}'s 40-tick raid attempt: raycast forward 2 blocks and break listed blocks. */
    public boolean raidBreakOnce() {
        if (this.level().isClientSide) return false;
        Vec3 dir = Vec3.directionFromRotation(0.0F, this.getYRot());
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double dx = Math.cos(angle) * RAID_ATTACK_REACH;
        double dz = Math.sin(angle) * RAID_ATTACK_REACH;
        Vec3 from = new Vec3(this.getX(), this.getY() + 0.5D + this.random.nextFloat(), this.getZ());
        Vec3 to = from.add(dx, 0.0D, dz);
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS) return false;
        BlockPos pos = hit.getBlockPos();
        BlockState state = this.level().getBlockState(pos);
        if (!canDestroy(state)) return false;
        if (this.level() instanceof ServerLevel server) {
            this.level().destroyBlock(pos, false);
        }
        return true;
    }

    public static boolean canDestroy(BlockState state) {
        Block block = state.getBlock();
        if (state.is(Blocks.IRON_DOOR) || state.is(Blocks.OAK_TRAPDOOR) || state.is(Blocks.CHEST)
                || state.is(Blocks.TRAPPED_CHEST) || state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_TRAPDOORS)) return true;
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
        return "hbm".equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace())
                && DESTROYABLE_IDS.contains(path);
    }

    /** {@code EntityAIBreaking}: mines obstruction blocks toward the target. */
    static final class BreakingGoal extends Goal {
        private final EntityFBI owner;
        private BlockPos marked;
        private int digTick;
        private int scanTick;

        BreakingGoal(EntityFBI owner) {
            this.owner = owner;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.owner.getTarget();
            if (target == null || !this.owner.getNavigation().isDone() || this.owner.distanceTo(target) <= 1.0D
                    || !(target.onGround() || !this.owner.hasLineOfSight(target))) return false;
            BlockPos hit = findObstacle();
            if (hit == null) return false;
            float hardness = this.owner.level().getBlockState(hit).getDestroySpeed(this.owner.level(), hit);
            if (hardness < 0F) return false;
            this.marked = hit;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.marked == null || !this.owner.isAlive()) return false;
            Vec3 delta = Vec3.atCenterOf(this.marked).subtract(this.owner.getX(),
                    this.owner.getY() + this.owner.getEyeHeight(), this.owner.getZ());
            return delta.length() <= 4.0D;
        }

        @Override
        public void start() {
            this.digTick = 0;
        }

        @Override
        public void stop() {
            this.marked = null;
            this.digTick = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (this.owner.tickCount % 10 == 0) {
                BlockPos hit = findObstacle();
                if (hit != null) this.marked = hit;
            }
            if (this.marked == null) {
                this.digTick = 0;
                return;
            }
            BlockState state = this.owner.level().getBlockState(this.marked);
            if (state.isAir()) {
                this.digTick = 0;
                return;
            }
            float hardness = state.getDestroySpeed(this.owner.level(), this.marked);
            if (hardness < 0F) {
                this.marked = null;
                return;
            }
            this.digTick++;
            int health = (int) (hardness / 3.0F);
            float str = health <= 0 ? 1.0F : (this.digTick * 0.05F) / health;
            if (str >= 1.0F) {
                this.digTick = 0;
                this.owner.level().destroyBlock(this.marked, false);
                this.marked = null;
            } else if (this.digTick % 5 == 0) {
                this.owner.swing(InteractionHand.MAIN_HAND);
                if (this.owner.level() instanceof ServerLevel server) {
                    server.destroyBlockProgress(this.owner.getId(), this.marked, (int) (str * 10F));
                }
                var sound = state.getSoundType();
                this.owner.level().playSound(null, this.marked, sound.getHitSound(), SoundSource.BLOCKS,
                        sound.getVolume() + 1.0F, sound.getPitch());
            }
        }

        private BlockPos findObstacle() {
            Vec3 eye = this.owner.getEyePosition();
            Vec3 dir = Vec3.directionFromRotation(this.owner.getXRot(), this.owner.getYRot());
            BlockHitResult hit = this.owner.level().clip(new ClipContext(eye, eye.add(dir.scale(2.0D)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.owner));
            if (hit.getType() == HitResult.Type.MISS) return null;
            return this.owner.level().getBlockState(hit.getBlockPos()).getDestroySpeed(this.owner.level(), hit.getBlockPos()) >= 0F
                    ? hit.getBlockPos() : null;
        }
    }
}
