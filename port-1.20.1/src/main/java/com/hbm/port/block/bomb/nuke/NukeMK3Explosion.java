package com.hbm.port.block.bomb.nuke;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.nuke.NukeEffects;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityNukeExplosionMK3}, the older "sliced" nuclear explosion used by F.L.E.I.J.A.,
 * The Prototype, The Blue Rinse and the custom nuke's schrabidium/euphemium stages.
 *
 * <p>The tick body is the original one: force load the centre chunk, add one to the per-tick column
 * budget (start 1024, i.e. {@code BombConfig.blastSpeed}), process that many columns of the
 * expanding spherical shell, play the thunder, and either apply the original entity damage
 * ({@code range * 2}, capped by {@code NukeEffects}) or, for the solinium variant, the original
 * 15,000..250,000 RAD pulse over {@code range}. The shell index maths, the
 * {@code nlimit = radius^2 * 4} termination and the {@code y} sweep bounds are copied verbatim,
 * including the integer division of the negative sweep tail.</p>
 *
 * <p>Block handling: the F.L.E.I.J.A. variant clears every block in the sphere except the original
 * {@code DecoBlockAlt} protection class, which has no ported counterpart; the port protects
 * unbreakable blocks (negative destroy speed, e.g. bedrock, barriers and the sellafield bedrock) so
 * a test or a world edit cannot delete them. The solinium variant reproduces
 * {@code ExplosionNukeGeneric.solinium}: grass/mycelium/waste earth/waste mycelium become dirt and
 * the plant-like materials (cactus, coral, leaves, plants, sponge, vine, gourd, wood) are removed.
 * The original {@code waste = true} MK3 path (vapor/waste block conversion plus fallout) is not used
 * by any of the seven stage-2 warheads and is not ported.</p>
 */
public class NukeMK3Explosion extends Entity {
    /** {@code EntityNukeExplosionMK3.extType}: 0 F.L.E.I.J.A., 1 solinium. */
    public static final int TYPE_FLEIJA = 0;
    public static final int TYPE_SOLINIUM = 1;

    /** {@code destructionRange}. */
    public int destructionRange;
    /** {@code speed}: columns processed per tick; {@code BombConfig.blastSpeed} on spawn. */
    public int speed = HbmConfig.blastSpeed();
    /** {@code extType}. */
    public int extType = TYPE_FLEIJA;
    /** {@code coefficient}/{@code coefficient2}: both 1 for the warheads in this slice. */
    public float coefficient = 1F;
    public float coefficient2 = 1F;
    /** {@code age}. */
    public int age;
    /** {@code did}. */
    public boolean did;

    private int n = 1;
    private int nlimit;
    private int lastX;
    private int lastZ;

    private int ticketX;
    private int ticketZ;
    private boolean forced;

    public NukeMK3Explosion(EntityType<? extends NukeMK3Explosion> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code EntityNukeExplosionMK3.statFacFleija}: range, path speed, coefficient 1, no fallout. */
    public static NukeMK3Explosion fleija(Level level, double x, double y, double z, int range) {
        return create(level, x, y, z, range, TYPE_FLEIJA);
    }

    /** {@code statFacFleija(...).makeSol()}. */
    public static NukeMK3Explosion solinium(Level level, double x, double y, double z, int range) {
        return create(level, x, y, z, range, TYPE_SOLINIUM);
    }

    private static NukeMK3Explosion create(Level level, double x, double y, double z, int range,
            int extType) {
        NukeMK3Explosion explosion = new NukeMK3Explosion(
                NukeBomb2Registration.MK3_EXPLOSION.get(), level);
        explosion.setPos(x, y, z);
        explosion.destructionRange = range;
        explosion.extType = extType;
        explosion.nlimit = range * range * 4;
        explosion.loadChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
        return explosion;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            this.loadChunk(Mth.floor(this.getX()) >> 4, Mth.floor(this.getZ()) >> 4);
        }

        if (!this.did) this.did = true;

        // The original incremented the budget before processing, and did not break out of the loop
        // when the shell passed nlimit.
        this.speed += 1;
        boolean finished = false;
        for (int i = 0; i < this.speed; i++) {
            if (this.update()) finished = true;
        }

        if (!finished) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 10_000F,
                    0.8F + this.random.nextFloat() * 0.2F);
            if (this.extType == TYPE_SOLINIUM) {
                this.radiate(15_000F, 250_000F, this.destructionRange);
            } else {
                NukeEffects.dealDamage(this.level(), this.getX(), this.getY(), this.getZ(),
                        this.destructionRange * 2D);
            }
        } else {
            this.clearChunkLoader();
            this.discard();
        }

        this.age++;
    }

    /** The original shell/leg/element spiral; returns true once {@code n > nlimit}. */
    private boolean update() {
        this.breakColumn(this.lastX, this.lastZ);
        int shell = (int) Math.floor((Math.sqrt(this.n) + 1) / 2D);
        int shell2 = this.extType == TYPE_SOLINIUM ? Math.max(shell * 2, 1) : shell * 2;
        if (shell2 == 0) return true;
        int leg = (int) Math.floor((this.n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        int element = (this.n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        this.lastX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        this.lastZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        this.n++;
        return this.n > this.nlimit;
    }

    private void breakColumn(int x, int z) {
        int radius2 = this.destructionRange * this.destructionRange;
        int dist = radius2 - (x * x + z * z);
        if (dist <= 0) return;
        int half = (int) Math.sqrt(dist);
        int top = (int) (half / this.coefficient2);
        int bottom = -half / (int) this.coefficient;
        for (int y = top; y > bottom; y--) {
            BlockPos pos = BlockPos.containing(this.getX() + x, this.getY() + y, this.getZ() + z);
            if (pos.getY() <= 0 || !this.level().isInWorldBounds(pos)) continue;
            if (this.extType == TYPE_SOLINIUM) {
                solinium(this.level(), pos);
            } else if (!protectedBlock(this.level(), pos)) {
                this.level().removeBlock(pos, false);
            }
        }
    }

    /** The {@code DecoBlockAlt} protection substitute: never carve unbreakable blocks. */
    private static boolean protectedBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getDestroySpeed(level, pos) < 0F;
    }

    /** {@code ExplosionNukeGeneric.solinium}. */
    public static void solinium(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM)
                || state.is(DecoRegistration.WASTE_EARTH.get())
                || state.is(DecoRegistration.WASTE_MYCELIUM.get())) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            return;
        }
        if (state.is(Blocks.CACTUS) || state.is(Blocks.SPONGE) || state.is(Blocks.WET_SPONGE)
                || state.is(Blocks.VINE) || state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)
                || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
                || state.is(BlockTags.PLANKS) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.CROPS)
                || state.is(BlockTags.CORAL_BLOCKS)) {
            level.removeBlock(pos, false);
        }
    }

    /** {@code ExplosionHurtUtil.doRadiation}: the original 15k..250k linear interpolation. */
    private void radiate(float outer, float inner, double radius) {
        AABB box = new AABB(this.getX() - radius, this.getY() - radius, this.getZ() - radius,
                this.getX() + radius, this.getY() + radius, this.getZ() + radius);
        List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity entity : entities) {
            Vec3 vec = new Vec3(this.getX() - entity.getX(), this.getY() - entity.getY(),
                    this.getZ() - entity.getZ());
            double dist = vec.length();
            if (dist > radius) continue;
            double interpolation = 1D - (dist / radius);
            float rad = (float) (outer + (inner - outer) * interpolation);
            RadiationContamination.contaminate(entity, ContaminationType.CREATIVE, rad);
        }
    }

    /** {@code EntityExplosionChunkloading.loadChunk}: only the centre chunk is ever forced. */
    public void loadChunk(int chunkX, int chunkZ) {
        if (this.forced || !(this.level() instanceof ServerLevel server)) return;
        this.ticketX = chunkX;
        this.ticketZ = chunkZ;
        this.forced = server.setChunkForced(chunkX, chunkZ, true);
    }

    public void clearChunkLoader() {
        if (this.forced && this.level() instanceof ServerLevel server) {
            server.setChunkForced(this.ticketX, this.ticketZ, false);
        }
        this.forced = false;
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("age", this.age);
        tag.putInt("destructionRange", this.destructionRange);
        tag.putInt("speed", this.speed);
        tag.putFloat("coefficient", this.coefficient);
        tag.putFloat("coefficient2", this.coefficient2);
        tag.putBoolean("did", this.did);
        tag.putInt("extType", this.extType);
        tag.putInt("n", this.n);
        tag.putInt("nlimit", this.nlimit);
        tag.putInt("lastX", this.lastX);
        tag.putInt("lastZ", this.lastZ);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getInt("age");
        this.destructionRange = tag.getInt("destructionRange");
        this.speed = tag.contains("speed") ? tag.getInt("speed") : HbmConfig.blastSpeed();
        this.coefficient = tag.getFloat("coefficient");
        this.coefficient2 = tag.getFloat("coefficient2");
        this.did = tag.getBoolean("did");
        this.extType = tag.getInt("extType");
        this.n = Math.max(tag.getInt("n"), 1);
        this.nlimit = tag.contains("nlimit") ? tag.getInt("nlimit")
                : this.destructionRange * this.destructionRange * 4;
        this.lastX = tag.getInt("lastX");
        this.lastZ = tag.getInt("lastZ");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
