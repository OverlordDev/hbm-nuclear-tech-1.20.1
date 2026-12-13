package com.hbm.port.block.bomb.nuke;

import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.nuke.NukeEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code EntityBalefire} and {@code ExplosionBalefire}: the crater of the Balefire Bomb and
 * of the custom nuke's antimatter stage.
 *
 * <p>The original walked the same expanding shell spiral as the MK3 explosion; for every column it
 * took the world height, computed {@code depth = maxdepth * dist / radius + sin(dist * 0.15 + 2) * 2}
 * with {@code maxdepth = 10 + radius * 0.25}, cleared down to it, placed a balefire block on the
 * crater floor with a 1/10 chance, and turned the five stone layers below the floor into
 * {@code sellafield_slaked}. The port keeps the shell, heights, depth curve, 1/10 fire chance and the
 * sellafield conversion ({@code hbm:sellafield_slaked} is registered by the missile slice). The
 * original {@code ModBlocks.balefire} block is not ported: vanilla fire stands in for it per column,
 * and one {@code entity_fire_lingering} balefire patch is spawned at ground zero by
 * {@link NukeBomb2Effects#balefire}. The schrabidium/euphemium cluster conversion inside the column
 * is omitted because those blocks are not ported. Documented in {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeBalefireExplosion extends Entity {
    /** {@code destructionRange}. */
    public int destructionRange;
    /** {@code speed}: columns per tick, starting at 1 and increasing by one each tick. */
    public int speed = 1;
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

    public NukeBalefireExplosion(EntityType<? extends NukeBalefireExplosion> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static NukeBalefireExplosion create(Level level, double x, double y, double z, int range) {
        NukeBalefireExplosion explosion = new NukeBalefireExplosion(
                NukeBomb2Registration.BALEFIRE_EXPLOSION.get(), level);
        explosion.setPos(x, y, z);
        explosion.destructionRange = range;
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

        this.speed += 1;
        boolean finished = false;
        for (int i = 0; i < this.speed; i++) {
            if (this.update()) {
                finished = true;
                this.clearChunkLoader();
                this.discard();
            }
        }

        if (!finished) {
            NukeEffects.dealDamage(this.level(), this.getX(), this.getY(), this.getZ(),
                    this.destructionRange * 2D);
        }
        this.age++;
    }

    /** The original balefire shell/leg/element spiral. */
    private boolean update() {
        if (this.n == 0) return true;
        this.breakColumn(this.lastX, this.lastZ);
        int shell = (int) Math.floor((Math.sqrt(this.n) + 1) / 2D);
        int shell2 = shell * 2;
        if (shell2 == 0) return true;
        int leg = (int) Math.floor((this.n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        int element = (this.n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        this.lastX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        this.lastZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        this.n++;
        return this.n > this.nlimit;
    }

    /** {@code ExplosionBalefire.breakColumn}; public so the tests can pin one column cheaply. */
    public void breakColumn(int x, int z) {
        int radius = this.destructionRange;
        int dist = (int) (radius - Math.sqrt(x * x + z * z));
        if (dist <= 0) return;
        int px = Mth.floor(this.getX()) + x;
        int pz = Mth.floor(this.getZ()) + z;
        if (!this.level().isInWorldBounds(new BlockPos(px, 0, pz))) return;

        int y = this.level().getHeight(Heightmap.Types.WORLD_SURFACE, px, pz);
        int maxDepth = (int) (10 + radius * 0.25D);
        int depth = (int) ((maxDepth * dist / (double) radius) + (Math.sin(dist * 0.15D + 2D) * 2D));
        depth = Math.max(y - depth, 0);

        while (y > depth) {
            this.level().removeBlock(new BlockPos(px, y, pz), false);
            y--;
        }
        if (this.level().random.nextInt(10) == 0) {
            BlockPos floor = new BlockPos(px, depth + 1, pz);
            if (this.level().getBlockState(floor).isAir()) {
                this.level().setBlockAndUpdate(floor, BaseFireBlock.getState(this.level(), floor));
            }
        }
        for (int i = depth; i > depth - 5; i--) {
            BlockPos pos = new BlockPos(px, i, pz);
            if (this.level().getBlockState(pos).is(Blocks.STONE)) {
                this.level().setBlockAndUpdate(pos,
                        MissileRegistration.SELLAFIELD.get().defaultBlockState());
            }
        }
    }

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
        tag.putBoolean("did", this.did);
        tag.putInt("n", this.n);
        tag.putInt("nlimit", this.nlimit);
        tag.putInt("lastX", this.lastX);
        tag.putInt("lastZ", this.lastZ);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getInt("age");
        this.destructionRange = tag.getInt("destructionRange");
        this.speed = tag.contains("speed") ? tag.getInt("speed") : 1;
        this.did = tag.getBoolean("did");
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
